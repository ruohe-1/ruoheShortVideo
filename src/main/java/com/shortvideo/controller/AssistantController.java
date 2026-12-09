package com.shortvideo.controller;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortvideo.annotation.PunishCheck;
import com.shortvideo.client.AiAssistantClient;
import com.shortvideo.common.Result;
import com.shortvideo.governance.*;
import com.shortvideo.pojo.dto.ai.*;
import com.shortvideo.pojo.vo.CursorPageVO;
import com.shortvideo.pojo.vo.ai.AiConversationVO;
import com.shortvideo.pojo.vo.ai.AiMemoryVO;
import com.shortvideo.pojo.vo.ai.AiMessageVO;
import com.shortvideo.pojo.vo.ai.AiUsageVO;
import com.shortvideo.services.AiAssistantChatServices;
import com.shortvideo.sse.DirectSseSink;
import com.shortvideo.sse.SseBus;
import com.shortvideo.util.CurrentHolderUtil;
import com.shortvideo.util.RedisConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

// AI助手控制器
@RestController
@RequestMapping("/api/assistant")
@Slf4j
public class AssistantController {
    @Autowired
    private AiAssistantClient aiAssistantClient;
    @Autowired
    private AiAssistantChatServices aiAssistantChatServices;
    @Autowired
    private RedisLock redisLock;
    @Autowired
    private RateLimiter rateLimiter;
    @Autowired
    private AiQuota aiQuota;
    @Autowired
    private CircuitBreaker circuitBreaker;
    @Autowired
    private RedisHealth redisHealth;
    @Autowired
    @Qualifier("aiChatExecutor")          // 必须写 bean 名，否则和另外两个线程池冲突
    private ExecutorService aiChatExecutor;
    @Autowired
    private SseBus sseBus;
    @Autowired
    private ObjectMapper objectMapper;

    @Value("${ai.chat.bucket-capacity:5}")
    private int bucketCapacity;
    @Value("${ai.chat.tokens-per-minute:10}")
    private int tokensPerMinute;
    // 并发锁 TTL：必须大于 spring.mvc.async.request-timeout（120s）
    @Value("${ai.chat.lock-seconds:180}")
    private long lockSeconds;
    @Value("${ai.stream.mode:bus}")
    private String streamMode;



    // invoke
//    @PostMapping("/chat")
    public Result<AssistantChatResponseDTO> chat(@RequestBody @Valid AssistantChatRequestDTO req) {
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        req.setUserId(userId);
        // 2) 限制历史条数，防止前端塞个超大 body 把模型上下文撑爆
        List<?> history = req.getHistory();
        if(history != null && history.size() > 10){
            req.setHistory(req.getHistory().subList(history.size() -10, history.size()));
        }

        //3. 调用python 异常统一转人话
        try {
            AssistantChatResponseDTO resp = aiAssistantClient.chat(req);
            if(resp == null || resp.getReply() == null || resp.getReply().isEmpty()){
                return Result.error(500, "AI 没有返回内容，请重试");
            }
            return Result.success(resp);
        }catch (Exception e){
            log.error("AI调用异常：{}", e.getMessage());
            return Result.error(500, "AI调用异常，请重试");
        }
    }

    // stream
//    为什么用 StreamingResponseBody 而不是 SseEmitter？
//    我们不需要服务端"主动推送"，只是把上游的字节转发给浏览器；
//    不占 SseEmitterManager 的 Map，也不用自己管心跳和清理；
//    客户端断开时 Tomcat 会直接抛 IOException，天然就能中断。
    @PostMapping(value = "/chat/stream",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> chatStream(
            @RequestBody @Valid AssistantChatRequestDTO req,
            HttpServletRequest request
    ){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return ResponseEntity.status(401).build();
        }
        //1. 并发锁 一个人同时只能有一条流(多标签页/连点/刷新重连防住)
        String lockKey = RedisConstants.AI_CHAT_LOCK_PREFIX + userId;
        String lockToken = redisLock.tryLock(lockKey, Duration.ofSeconds(lockSeconds));
        if(lockToken == null){
            return tooMany("AI 正在回答上一条，请稍候再发");
        }
        //2. 分钟令牌桶: 限流 被拒时一定要把锁还回去，否则用户会被自己锁住
        if(!rateLimiter.tryAcquire("assistant",String.valueOf(userId),
                bucketCapacity, tokensPerMinute, 1)){
            redisLock.unlock(lockKey, lockToken);
            return tooMany("提问太频繁了，请稍后再试");
        }
        //3. 今日额度：超了直接告诉他 别等他等到回答一半才断
        if(aiQuota.isOverTodayQuota(userId)){
            redisLock.unlock(lockKey, lockToken);
            return tooMany("今天的 AI 额度已经用完了，明天再来吧");
        }

        req.setUserId(userId);
        //历史条数截断
//        List<?> history = req.getHistory();
//        if(history != null && history.size() > 10){
//            req.setHistory(req.getHistory().subList(history.size() -10, history.size()));
//        }
        // 改为了从数据库读取历史消息而不是前端传过来的，所以这里不需要截断
//        StreamingResponseBody body = outputStream -> {
//            try {
////                aiAssistantClient.streamTo(req, outputStream);
//                aiAssistantChatServices.streamChat(req,userId,outputStream);
//            }catch (IOException e) {
//                // 用户点"停止生成"或关页面也会走到这里，属于正常现象，用 debug 级别
//                log.debug("AI 流结束: {}", e.getMessage());
//            }finally {
//                // 正常结束 / 点停止 / 异常，都要还锁
//                redisLock.unlock(lockKey, lockToken);
//            }
//        };
//
//        return ResponseEntity.ok()
//                .contentType(MediaType.TEXT_EVENT_STREAM)
//                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
//                .header("X-Accel-Buffering", "no")// // 防中间层缓冲
//                .body(body);

        //todo 多实例扇出改造后
        // 开关 出问题先切 local，行为退回单机，一行配置的事
        if("local".equalsIgnoreCase(streamMode)){
            return sseResponse( out -> {
                try{
                    aiAssistantChatServices.streamChat(req,userId,new DirectSseSink(out,objectMapper));
                }catch (Exception e){
                    log.debug("[ai] 流式结束（local）{}", e.getMessage());
                }finally {
                    redisLock.unlock(lockKey, lockToken);
                }
            });
        }
        // bus模式 生成丢线程池，HTTP 响应立刻转成订阅者
        String key = streamKey(userId,req.getClientMsgId());
        aiChatExecutor.execute(() -> {
            try{
                aiAssistantChatServices.streamChat(req,userId,sseBus.sink(key));
            }catch (Exception e){
                log.warn("[ai] 生成失败 key={}", key, e);
            }finally {
                redisLock.unlock(lockKey, lockToken);   // 锁在生成线程里释放
                sseBus.finish(key);
            }
        });
        return attach(key,0);
    }

    //断点续传 浏览器带上最后收到的序号重新接上
    @GetMapping("/chat/stream/{clientMsgId}")
    public ResponseEntity<StreamingResponseBody> attachStream(
            @PathVariable String clientMsgId,
            @RequestParam(required = false, defaultValue = "0") long from,
            HttpServletRequest request
    ){
        Long userId = CurrentHolderUtil.getCurrent();
        if (userId == null) return tooMany("用户未登录");
        return attach(streamKey(userId,clientMsgId),from);

    }


    //
    private ResponseEntity<StreamingResponseBody> attach(String key, long from) {
        StreamingResponseBody body = out -> {
            long sent = Math.max(from,0);
            String lastId = sent > 0 ? sent + "-0" : "0-0";//续传时直接从 "<seq>-0" 起读，一条历史都不用扫
//            int idle = 0;
            long deadline = System.currentTimeMillis() + 5 * 60_000;   // 最多挂 5 分钟
            long lastEventAt = System.currentTimeMillis();
            int tick = 0;
            try{
                while(System.currentTimeMillis() < deadline){
                    List<SseBus.Entry> batch;
                    try {
                        batch = sseBus.read(key, lastId);
                    } catch (Exception e) {
                        // 双保险：read 内部已兜过，这里再兜一次，保证循环不会因为异常空转
                        log.warn("[ai] attach 读取异常 key={}", key, e);
                        batch = List.of();
                    }
                    if(batch.isEmpty()){
                        // 200ms 一次短轮询；不要空转，一定要 sleep 让出 CPU
                        try {
                            Thread.sleep(200);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                        // 每 5 秒补一个注释行当心跳，防止 Nginx / 浏览器把静默连接掐掉
                        if (++ tick % 25 == 0) {
                            out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));// 保活，防 Nginx 掐连
                            out.flush();
                        }
                        if (System.currentTimeMillis() - lastEventAt > 45_000) {
                            writeSseRaw(out, ++sent, "error",
                                    "{\"code\":\"INTERRUPTED\",\"message\":\"回答中断了，请重新提问\"}");
                            return;
                        }
//                        if(++idle >= 3){ // 45 秒一个事件都没有 → 收尾
//                            writeSseRaw(out, ++sent, "error",
//                                    "{\"code\":\"INTERRUPTED\",\"message\":\"回答中断了，请重新提问\"}");
//                            return;
//                        }
                        continue;
                    }
//                    idle = 0;
                    for(SseBus.Entry entry : batch){
                        lastId = entry.redisId();
                        if(entry.seq() <= sent) continue; // 续传时跳过重复事件
                        sent = entry.seq();
                        lastEventAt = System.currentTimeMillis();
                        writeSseRaw(out, entry.seq(), entry.event(), entry.json());
                        if("done".equals(entry.event()) || "error".equals(entry.event())) return;
                    }
                }
            }catch (IOException e){
                // 浏览器断开：生成线程照常跑完、照常落库，用户重连后从 from 续上
                log.debug("[ai] 浏览器断开 key={}", key);
            }catch (Exception e){
                log.error("[ai] 流式结束 key={}", key, e);
            }
        };
        return sseResponse(body);
    }

    // 将数据写出
    private static void writeSseRaw(OutputStream out, long seq, String event, String json)
            throws IOException {
        String block = "id: " + seq + "\nevent: " + event + "\ndata: " + json + "\n\n";
        out.write(block.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    // 生成 key
    private String streamKey(Long userId, String clientMsgId) {
        return RedisConstants.AI_STREAM_PREFIX + userId + ":" + clientMsgId;
    }


    //
    private ResponseEntity<StreamingResponseBody> sseResponse(StreamingResponseBody body) {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                .header("X-Accel-Buffering", "no")// // 防中间层缓冲
                .body(body);
    }

    //获取会话列表
    @GetMapping("/conversations")
    public Result<List<AiConversationVO>> conversations(
            @RequestParam(required = false,defaultValue = "10") Integer size
    ){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        return Result.success(aiAssistantChatServices.listConversations(userId,size));
    }

    //获取会话详情
    @GetMapping("/conversations/{id}/messages")
    public Result<CursorPageVO<AiMessageVO>> messages(
            @PathVariable("id") Long id,
            @RequestParam(required = false,defaultValue = "50") Integer size,
            @RequestParam(required = false,defaultValue = "0") Long lastId
    ){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        CursorPageVO<AiMessageVO> messages = aiAssistantChatServices.listMessages(userId, id, size, lastId);
        return Result.success(messages);
    }

    //软删除会话列表
    @DeleteMapping("/conversations/{id}")
    public Result<Void> deleteConversation(@PathVariable("id") Long id){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        if(!aiAssistantChatServices.deleteConversation(id,userId))
        {
            return Result.error(403, "删除失败");
        }
        return Result.success();
    }

    //失败重试
    @PostMapping(value = "/chat/stream/regenerate",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> regenerate(
            @RequestBody @Valid RegenerateDTO regenerateDTO
    ){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return ResponseEntity.status(401).build();
        }
        // 和流式调用用同一把锁 不允许一边生成一边重试？
        String lockKey = RedisConstants.AI_CHAT_LOCK_PREFIX + userId;
        String lockToken = redisLock.tryLock(lockKey, Duration.ofSeconds(lockSeconds));
        if(lockToken == null){
            return tooMany("AI 正在回答上一条，请稍候再发");
        }
        //2. 限流
        if(!rateLimiter.tryAcquire("assistant",String.valueOf(userId),
                bucketCapacity, tokensPerMinute, 1)){
            redisLock.unlock(lockKey, lockToken);
            return tooMany("提问太频繁了，请稍后再试");
        }
        regenerateDTO.setUserId(userId);
//        StreamingResponseBody body = outputStream -> {
//           try {
//               aiAssistantChatServices.regenerate(regenerateDTO, outputStream);
//           }catch (IOException e){
//               log.debug("AI 流结束: {}", e.getMessage());
//           }finally {
//               redisLock.unlock(lockKey, lockToken);
//           }
//        };
        if("local".equals(streamMode)) {
            return sseResponse(out -> {
                try {
                    aiAssistantChatServices.regenerate(regenerateDTO, new DirectSseSink(out, objectMapper));
                } catch (Exception e) {
                    log.debug("[ai] 流式结束（local）{}", e.getMessage());
                } finally {
                    redisLock.unlock(lockKey, lockToken);
                }
            });
        }
        // bus模式
        String key = streamKey(userId,"r" + regenerateDTO.getRegenerateMessageId());
        aiChatExecutor.execute(() ->{
            try {
                aiAssistantChatServices.regenerate(regenerateDTO, sseBus.sink(key));
            }catch (Exception e){
                log.warn("[ai] 生成失败 key={}", key, e);
            }finally {
                redisLock.unlock(lockKey, lockToken);
                sseBus.finish(key);
            }
        });
        return attach(key, 0);


//        return ResponseEntity.ok()
//                .contentType(MediaType.TEXT_EVENT_STREAM)
//                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
//                .header("X-Accel-Buffering", "no")// // 防中间层缓冲
//                .body(body);}
    }

    //重命名会话
    @PutMapping("/conversations/{id}")
    public Result<Void> renameConversation(@PathVariable("id") Long id,
                                           @RequestBody @Valid ConversationRenameDTO dto){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        if(!aiAssistantChatServices.renameConversation(id, userId, dto)){
            return Result.error(403, "重命名失败");
        }
        return Result.success();
    }
    // 清空某个会话记忆：摘要+热窗口 消息本身保留
    @DeleteMapping("/conversations/{id}/memory")
    public Result<Void> clearMemory(@PathVariable Long id){
        Long userId = CurrentHolderUtil.getCurrent();
        boolean ok = aiAssistantChatServices.clearMemory(id, userId);
        if(!ok){
            return Result.error(403, "会话不存在或不属于你");
        }
        return Result.success();
    }

    //记忆总览：长期画像+本会话摘要+热窗口条数(记忆面板用)
    @GetMapping("/memory")
    public Result<AiMemoryVO> memory(@RequestParam(required = false)Long conversationId){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        return Result.success(aiAssistantChatServices.getMemory(userId, conversationId));
    }
    //清除长期画像
    @DeleteMapping("/memory/profile")
    public Result<Void> clearProfile(){
        Long userId =  CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        aiAssistantChatServices.clearProfile(userId);
        return Result.success();
    }
    // 消息反馈 前端点赞跟踩走的这里
    @PutMapping("/messages/{messageId}/feedback")
    public Result<Void> feedback(@PathVariable Long messageId,
                                 @RequestBody @Valid MessageFeedbackDTO dto){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null || messageId == null){
            return Result.error(401, "用户未登录");
        }
        if(!aiAssistantChatServices.feedback(userId, messageId, dto.getFeedback(), dto.getReason(),dto.getConversationId())){
            return Result.error(403, "只能给自己会话里的回答反馈");
        }
        return Result.success();
    }


    // 今日用量 这里不触及数据库 所有会话共用这一个用量
    @GetMapping("usage")
    public Result<AiUsageVO> usage(){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        long used = aiQuota.todayTokens(userId);
        int dailyLimit = aiQuota.getDailyLimit();
        AiUsageVO vo = new AiUsageVO();
        vo.setTodayTokens(used);
        vo.setDailyLimit(dailyLimit);
        vo.setRemaining(Math.max(dailyLimit - used, 0));
        return Result.success(vo);
    }


    // 429 统一出口：回普通 JSON，前端 sse.js 会读 msg 显示成气泡错误
    private ResponseEntity<StreamingResponseBody> tooMany(String message) {
        return ResponseEntity.status(429)
                .contentType(MediaType.APPLICATION_JSON)
//                .body(Result.error(429, message));
                .body(outputStream -> {
                    outputStream.write(("{\"code\":429,\"msg\":\"" + message + "\",\"data\":null}").getBytes());
                });
    }
    // 服务健康(报告状态)
    @GetMapping("/health")
    public Result<Map<String,Object>> health(){
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("python",circuitBreaker.status(CircuitBreaker.PYTHON_AI));
        data.put("memory",circuitBreaker.status(CircuitBreaker.PYTHON_MEMORY));
        data.put("knowledge",circuitBreaker.status(CircuitBreaker.PYTHON_KNOWLEDGE));
        data.put("redis",redisHealth.isUp() ? "UP" : "DOWN");
        return Result.success(data);
    }

    // 指标面板 all ：是否想看全站汇总。只有 role>=2 真正生效，其他人会被降级成"只看自己"
    @GetMapping("/metrics")
    public Result<Map<String,Object>> metrics(@RequestParam(defaultValue = "7") Integer days,
                                              @RequestParam(defaultValue = "false") Boolean all){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        return Result.success(aiAssistantChatServices.metrics(userId, days, all));
    }

    // 测试用 手动开闸
    @PostMapping("/health/trip")
    public Result<String> trip(@RequestParam(defaultValue = "python-ai") String name){
        circuitBreaker.forceOpen(name);
        return  Result.success("已开闸：" + name);
    }

    // 测试用 手动关闸
    @PostMapping("/health/clear")
    public Result<String> clear(@RequestParam(defaultValue = "python-ai") String name){
        circuitBreaker.reset(name);
        return  Result.success("已恢复：" + name);
    }
}
