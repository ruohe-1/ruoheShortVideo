package com.shortvideo.consumer;


import com.rabbitmq.client.Channel;
import com.shortvideo.client.PythonMemoryClient;
import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.mapper.AiConversationSummaryMapper;
import com.shortvideo.mapper.AiMessageMapper;
import com.shortvideo.mq.AiProfileProducer;
import com.shortvideo.pojo.dto.ai.AiSummaryEvent;
import com.shortvideo.pojo.dto.ai.AiSummaryRequestDTO;
import com.shortvideo.pojo.dto.ai.AssistantMessageDTO;
import com.shortvideo.pojo.entity.ai.AiConversationSummary;
import com.shortvideo.pojo.entity.ai.AiMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class AiSummaryConsumer {
    // 最近 6 条永远保持原文：摘要会丢细节，最近的对话必须原样给模型
    private static final int KEEP_RECENT = 6;
    // 参与摘要的最少条数 否则每轮都调一次模型，费钱又没意义
    private static final int MIN_BATCH = 6;
    // 一次最多看 40 条，防止积压久了把一整个会话塞给模型
    private static final int SCAN_LIMIT = 40;

    @Autowired
    private AiConversationSummaryMapper summaryMapper;
    @Autowired
    private AiMessageMapper aiMessageMapper;
    @Autowired
    private PythonMemoryClient pythonMemoryClient;
    @Autowired
    private AiProfileProducer aiProfileProducer;
    //concurrency = "1"：同一个会话的摘要串行更新，水位线不会被两个线程来回覆盖
    @RabbitListener(queues = RabbitMQConfig.AI_SUMMARY_QUEUE,concurrency = "1")
    public void onMessage(AiSummaryEvent event, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) Long deliveryTag) throws IOException {
        Long conversationId = event.getConversationId();
        Long userId = event.getUserId();
        try {
            AiConversationSummary row = summaryMapper.selectByConversation(conversationId, userId);
            long coveredUntil = (row == null || row.getCoveredUntilId() == null) ? 0L : row.getCoveredUntilId();

            // 取水位线之后的消息
            List<AiMessage> rows = aiMessageMapper.selectAfter(conversationId, coveredUntil, SCAN_LIMIT);
            // 攒不够一批就直接返回：下一轮还会再触发
            if (rows == null || rows.size() <= KEEP_RECENT) {
                return;
            }
            //  最近 KEEP_RECENT 条留着原文，只把前面的打包进摘要
            List<AiMessage> block = rows.subList(0, rows.size() - KEEP_RECENT);
            if (block.size() < MIN_BATCH) {
                return;
            }
            List<AssistantMessageDTO> messages = new ArrayList<>();
            long newWatermark = coveredUntil;
            for (AiMessage message : block) {
                // 同一批里如果有失败/中断的残句，不要写进摘要（会污染事实）
                if (!"user".equals(message.getRole()) && !"assistant".equals(message.getRole())) continue;
                if (!"DONE".equals(message.getStatus())) continue;
                if (message.getContent() == null || message.getContent().isBlank()) continue;
                AssistantMessageDTO dto = new AssistantMessageDTO();
                dto.setRole(message.getRole());
                dto.setContent(message.getContent());
                messages.add(dto);
                newWatermark = message.getId();// 水位线跟着实际写进摘要的最后一条走
            }
            if (messages.size() < MIN_BATCH) {
                return;
            }
            AiSummaryRequestDTO req = new AiSummaryRequestDTO();
            req.setPreviousSummary((row == null || row.getSummary() == null ? "" : row.getSummary()));
            req.setMessages(messages);

            String summary = pythonMemoryClient.summarize(req);
            AiConversationSummary update = new AiConversationSummary();
            update.setConversationId(conversationId);
            update.setUserId(userId);
            update.setSummary(summary);
            update.setCoveredUntilId(newWatermark);
            summaryMapper.upsert(update);
            // 更新用户画像 摘要变了才有新信息可沉淀，这里才投画像事件（失败只 log，不影响摘要）
            aiProfileProducer.profile(userId);
            log.info("[memory] 摘要更新 conversation={} coveredUntil={} 新摘要 {} 字",
                    conversationId, newWatermark, summary.length());
            channel.basicAck(deliveryTag, false);
        }catch (Exception e){
            // 摘要失败不影响任何用户可见功能：水位线没动，下一轮会重来
            // 摘要失败不影响任何用户可见功能：水位线没动，下一轮会重来
            // 打完整异常，不要只打 getMessage()，否则 SocketTimeoutException 这类根因会被吞掉
            channel.basicNack(deliveryTag, false, false);
            log.warn("[memory] 摘要更新失败 conversation={}", conversationId, e);

        }
    }

}
