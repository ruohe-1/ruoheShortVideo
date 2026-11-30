package com.shortvideo.mq;


import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.pojo.dto.ai.RagIndexEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RagIndexProducer {
    private final RabbitTemplate rabbitTemplate;

    public void upsert(String source,String sourceId){
        publish(RagIndexEvent.upsert(source, sourceId));
    }
    public void delete(String source,String sourceId){
        publish(RagIndexEvent.delete(source, sourceId));
    }
    /* 消费失败时投进延迟队列，30 秒后自动回到主队列。 */
    public void retry(RagIndexEvent event){
        // 发到默认交换机 通过路由键
        rabbitTemplate.convertAndSend(RabbitMQConfig.RAG_INDEX_RETRY_QUEUE, event);
    }

    private void publish(RagIndexEvent event){
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.RAG_INDEX_EXCHANGE,
                    RabbitMQConfig.RAG_INDEX_ROUTING_KEY,
                    event
            );
        }catch (Exception e){
            // MQ 挂了也不能让审核失败。这种极端情况靠第 4 批的巡检 + rebuild 兜。
            log.error("[rag] 索引事件投递失败 {}:{}", event.getSource(), event.getSourceId(), e);
        }
    }
}
