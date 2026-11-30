package com.shortvideo.mq;


import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.pojo.dto.ai.AiSummaryEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// 摘要任务投递
@Component
@Slf4j
@RequiredArgsConstructor
public class AiSummaryProducer {
    private final RabbitTemplate rabbitTemplate;

    // 每轮回答结束后投一次；摘要只是"省 token"的优化，发不出去不能影响回答
    public void summary(Long conversationId,Long userId){
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.AI_SUMMARY_EXCHANGE,
                    RabbitMQConfig.AI_SUMMARY_ROUTING_KEY,
                    new AiSummaryEvent(conversationId, userId)
            );
        }catch (Exception e){
            log.warn("[memory] 摘要事件投递失败 conversation={}", conversationId, e);
        }
    }
}
