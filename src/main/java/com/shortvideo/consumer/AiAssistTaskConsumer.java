package com.shortvideo.consumer;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.shortvideo.client.AiAuditClient;
import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.mapper.AssistTaskMapper;
import com.shortvideo.pojo.dto.ai.AiAssistMessageDTO;
import com.shortvideo.pojo.dto.ai.AiTitleRequestDTO;
import com.shortvideo.pojo.dto.ai.AiTitleResponseDTO;
import com.shortvideo.pojo.entity.ai.AssistTask;
import com.shortvideo.sse.SseBus;
import com.shortvideo.util.RedisConstants;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;


@Component
@Slf4j
public class AiAssistTaskConsumer {

    @Resource
    private AssistTaskMapper assistTaskMapper;
    @Resource
    private AiAuditClient aiAuditClient;
//    @Autowired
//    private SseEmitterManager sseEmitterManager;
    @Autowired
    private ObjectMapper objectMapper; // 统一序列化器 避免底层序列化器跟alibaba冲突
    @Autowired
    private SseBus sseBus;

    private String streamKey(String taskId) {
        return RedisConstants.AI_TASK_STREAM_PREFIX + taskId;
    }
    // Python端是一次 ainvoke，没有节点级回调，这里用定时器做分阶段伪进度
    private final ScheduledExecutorService ticker = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "assist-progress");
        t.setDaemon(true);
        return t;
    });

    @RabbitListener(queues = RabbitMQConfig.AI_TITLE_QUEUE,concurrency = "1-2") //
    public void onMessage(AiAssistMessageDTO msg, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG)long tag) throws IOException{
        String taskId = msg.getTaskId();
        try {
            AssistTask task = assistTaskMapper.selectByTaskId(taskId);
            if (task == null
                    || "SUCCESS".equalsIgnoreCase(task.getStatus())
                    || "FAILED".equalsIgnoreCase(task.getStatus()))  {
                channel.basicAck(tag, false); // 幂等 false是 只确认当前的信息 true是确认这条之前的所有信息
                return;
            }

            // 先转PROCESSING 否则后续进度更新会失败 updateProgressIfRunning 的 status='PROCESSING' 永远不成立
            assistTaskMapper.markProcessing(taskId);
            pushProgress(taskId,20,"正在下载与解析视频");

            // 使用AtomicInteger来避免多线程环境下的进度更新问题 假进度
//            AtomicInteger progress = new AtomicInteger(20);
//            ScheduledFuture<?>[] tickRef = new ScheduledFuture<?>[1];
//            tickRef[0] = ticker.scheduleAtFixedRate(() -> {
//                int cur = progress.get();
//                if ( cur >= 80) {
//                    log.info("AI标题生成任务进度已达到80，返回");
//                    tickRef[0].cancel(false);
//                    return;
//                }
//                int next = Math.min(80,cur + 5);
//                progress.set(next);
//                try {
//                    pushProgress(taskId,next,stageMsg(next));
//                }catch (Exception e){
//                    log.error("AI标题生成任务进度推送失败", e);
//                }
//            },5,5, TimeUnit.SECONDS);
            // 真进度 删掉原来的 timer 与 stageMsg，改成"只在长时间没有真实上报时微涨"
            AtomicInteger last = new AtomicInteger(0); // 上一次的进度
            AtomicLong lastChange = new AtomicLong(System.currentTimeMillis()); // 上一次更新时间
            ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r,"assist-hb-"+taskId);
                t.setDaemon(true);
                return t;
            });
            try{
                heartbeat.scheduleAtFixedRate(() -> {
                    try{
                        AssistTask now = assistTaskMapper.selectByTaskId(taskId);
                        if(now == null) return;
                        int cur = now.getProgress() == null ? 0: now.getProgress();
                        if(cur != last.get()){  // 有真实进度 → 记时间，什么都不做
                            last.set(cur);
                            lastChange.set(System.currentTimeMillis());
                            return;
                        }
                        // 跟上次进度一致 可能卡住了
                        if(System.currentTimeMillis() - lastChange.get() < 12_000)
                            return; // 12 秒内有动静就闭嘴
                        int creep = Math.min(88,cur +2); // 每次最多 +2，且永远不越过 88
                        assistTaskMapper.updateProgressIfRunning(taskId, creep, "模型正在思考…");
                        sseBus.sink(RedisConstants.AI_TASK_STREAM_PREFIX + taskId)
                                .send("progress", Map.of("status","PROCESSING","progress",creep,"msg","模型正在思考…"));
                        lastChange.set(System.currentTimeMillis());
                    }catch (Exception e) {
                        log.debug("[assist] 心跳推进度失败 taskId={}", taskId);
                    }
                }, 5, 5, TimeUnit.SECONDS);
            }finally {
                // 原本是放在上一个try-catch中的 不过是属于runnable里面的 第一次执行（5 秒后）就把自己 shutdown
                heartbeat.shutdown(); // 确保定时器在 finally 块中关闭
            }
            AiTitleResponseDTO resp = new AiTitleResponseDTO();
            try {
                AiTitleRequestDTO req = new AiTitleRequestDTO();
                req.setVideo_url(msg.getVideoUrl());
                req.setMax_retries(task.getMaxRetries());
                req.setTaskId(taskId);
                resp = aiAuditClient.generateTitle(req); //同步阻塞调用
            }catch (Exception e){
                log.error("AI标题生成任务处理失败", e);
                // 取消定时器
//                tickRef[0].cancel(false);
            }
            if (resp == null){
                fail(taskId, "AI 服务无响应或返回为空");
            }else {
                // 使用jackson 落库 保证  result_json 与 SSE 推送字段名完全一致
                //这里得 取消定时器否则 一直是更新80
//                tickRef[0].cancel(false);
                pushProgress(taskId,90,"结果整理中");
                String respJson = objectMapper.writeValueAsString(resp);
                String coreText = resp.getCoreText();
                assistTaskMapper.updateSuccess(taskId, respJson,coreText);
//                sseEmitterManager.push(taskId, "done", resp);
//                sseEmitterManager.complete(taskId);
                sseBus.sink(streamKey(taskId)).send("done", resp);
                sseBus.finish(streamKey(taskId));
            }
            channel.basicAck(tag, false);
        }catch (Exception e){
            log.error("AI标题生成任务处理失败", e);
            fail(taskId, e.getMessage());
            channel.basicAck(tag, false); // 不重投，避免毒消息死循环
        }

    }

    private void pushProgress(String taskId,int progess,String msg){
//       assistTaskMapper.updateProgress(taskId,progess,msg);
//       sseEmitterManager.push(taskId, "progress",
//               Map.of("status","PROCESSING","progress",progess,"msg",msg));
        int rows = assistTaskMapper.updateProgressIfRunning(taskId,progess,msg);
        if(rows == 0){
            //  任务已结束（或进度倒退）：库里不收，事件流也别推
            return;
        }
        sseBus.sink(streamKey(taskId)).send("progress",
                Map.of("status","PROCESSING","progress",progess,"msg",msg));
    }

    private void fail(String taskId, String reason){
        String r = (reason == null || reason.isBlank()) ? "未知错误" : reason;
        try {
            assistTaskMapper.updateFailed(taskId,r);

        }catch (Exception e){
            log.error("写入失败状态出错 taskId={}", taskId, e);
        }
//        sseEmitterManager.push(taskId,"failed",
//                Map.of("msg",r));
//        sseEmitterManager.complete(taskId);
        sseBus.sink(streamKey(taskId)).send("failed",
                Map.of("msg",r));
        sseBus.finish(streamKey(taskId));
    }

    private static String stageMsg(int progress){
        if(progress<35) return "正在识别画面文字";
        if(progress<50) return "正在提取创作要素";
        if(progress<65) return "正在生成候选标题与文案";
        return "正在进行合规校验";
    }


}
