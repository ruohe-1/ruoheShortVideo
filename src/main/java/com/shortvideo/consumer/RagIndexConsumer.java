package com.shortvideo.consumer;


import com.rabbitmq.client.Channel;
import com.shortvideo.client.PythonKnowledgeClient;
import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.mapper.InternalMapper;
import com.shortvideo.mq.RagIndexProducer;
import com.shortvideo.pojo.dto.ai.KnowledgeUpsertRequestDTO;
import com.shortvideo.pojo.dto.ai.RagIndexEvent;
import com.shortvideo.pojo.vo.ai.VideoKnowledgeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class RagIndexConsumer {
    //首次+2次重试 = 一共3次尝试
    private static final int MAX_ATTEMPTS = 3;

    private final InternalMapper internalMapper;
    private final PythonKnowledgeClient pythonKnowledgeClient;
    private final RagIndexProducer ragIndexProducer;

    // concurrency = "1"：同一个队列串行消费，天然避免同一个视频的写入交织
    @RabbitListener(queues = RabbitMQConfig.RAG_INDEX_QUEUE,concurrency = "1")
    public void onMessage(RagIndexEvent event, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long tag) throws IOException{
        try {
            if("delete".equals(event.getAction())){
                handleDelete(event);
            }else {
                handleUpsert(event);
            }
            channel.basicAck(tag, false);
        }catch (Exception e){
            onFailure(event, channel, tag, e);
        }
    }

    // 处理删除事件
    private void handleDelete(RagIndexEvent event) {
        Long videoId = toLong(event.getSourceId());
        VideoKnowledgeVO vo = videoId == null ? null : internalMapper.selectVideoKnowledge(videoId);
        // 视频行还在、而且是上架状态 → 说明删除事件已经过时（又被审核通过了）
        if( vo != null && Integer.valueOf(1).equals(vo.getStatus())){
            log.info("[rag] 跳过 delete：视频 {} 已重新上架", videoId);
            return;
        }
        pythonKnowledgeClient.delete(event.getSource(), event.getSourceId());
        log.info("[rag] 删除索引成功 {}={}", event.getSource(), event.getSourceId());

    }

    // 处理添加事件
    /*
    幂等 + 乱序保护 不看消息版本号，直接问数据库现状
    消息从入队到消费可能隔几十秒，这期间视频可能已经被下架
    「数据库是唯一真相源」比任何版本号都可靠，也不用存 Redis
     */
    private void handleUpsert(RagIndexEvent event) {
        Long videoId = toLong(event.getSourceId());
        VideoKnowledgeVO videoKnowledgeVO = videoId == null ? null : internalMapper.selectVideoKnowledge(videoId);
        if(videoKnowledgeVO == null){
            log.info("[rag] 跳过 upsert：视频 {} 已不存在", event.getSourceId());
            return;
        }
        if(!Integer.valueOf(1).equals(videoKnowledgeVO.getStatus())){ //包装类比较用equals而不是==
            //Integer.valueOf(1).equals(x) 是 null 安全的
            log.info("[rag] 跳过 upsert：视频 {} 当前 status={}，不是上架状态", videoId, videoKnowledgeVO.getStatus());
            return;
        }
        String content = buildContent(videoKnowledgeVO);
        pythonKnowledgeClient.upsert(KnowledgeUpsertRequestDTO.builder()
                .source("video")
                .sourceId(String.valueOf(videoId))
                .title(videoKnowledgeVO.getTitle())
                .content(content)
                .videoId(videoId)
                .authorName(videoKnowledgeVO.getAuthorName())
                .build());
        log.info("[rag] 索引成功 video={}", videoId);
    }

    // 处理失败
    private void onFailure(RagIndexEvent event, Channel channel, long tag, Exception e) throws IOException {
        int attempts = event.getAttempts() == null ? 0 : event.getAttempts();
        if(attempts + 1 >= MAX_ATTEMPTS){ // 重试到达上限 进到死信队列
            log.error("[rag] 索引最终失败，转入死信 action={} {}:{} attempts={}",
                    event.getAction(), event.getSource(), event.getSourceId(), attempts + 1, e);
            // requeue=false → 按主队列的 x-dead-letter-* 进 rag.index.dlq
            channel.basicNack(tag, false, false);
            return;
        }
        // 重试次数+1
        event.setAttempts(attempts + 1);
        // 进30s延迟
        ragIndexProducer.retry(event);
        channel.basicAck(tag, false);    // 原消息必须 ack，否则主队列会一直重复投
        log.warn("[rag] 索引失败，30 秒后第 {} 次重试 action={} {}:{} 原因={}",
                event.getAttempts(), event.getAction(),
                event.getSource(), event.getSourceId(), e.getMessage());
    }

    // 构建字符串内容 把视频字段拼成一段自然语言。标题和 core_text 放最前面，截断时信号也不丢
    private String buildContent(VideoKnowledgeVO videoKnowledgeVO) {
        StringBuilder sb = new StringBuilder();
        appendLine(sb,"标题",videoKnowledgeVO.getTitle());
        appendLine(sb, "分类", videoKnowledgeVO.getCategoryName());
        appendLine(sb, "标签", videoKnowledgeVO.getTags());
        appendLine(sb, "作者", videoKnowledgeVO.getAuthorName());
        appendLine(sb, "内容", truncate(videoKnowledgeVO.getCoreText(), 6000));
        appendLine(sb, "描述", truncate(videoKnowledgeVO.getDescription(), 6000));
        return sb.toString().trim();
    }
    private String truncate(String text, int max) {
        if (text == null) return null;
        String t = text.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private void appendLine(StringBuilder sb, String label, String value) {
        if(value == null || value.isBlank()) return;
        sb.append(label).append(": ").append(value.trim()).append("\n");
    }

    // 将 sourceId 从字符串转成 Long
    private Long toLong(String sourceId) {
        try {
            return Long.valueOf(sourceId);
        } catch (Exception e) {
            return null;
        }

    }
}
