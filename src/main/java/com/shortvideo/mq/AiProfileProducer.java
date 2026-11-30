package com.shortvideo.mq;


import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.pojo.dto.ai.AiProfileEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

// 用户画像任务投递
@Component
@Slf4j
public class AiProfileProducer {
    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void profile(Long userId){
        if (userId == null) {
            return;
        }
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.AI_PROFILE_EXCHANGE,
                    RabbitMQConfig.AI_PROFILE_ROUTING_KEY,
                    new AiProfileEvent(userId)
            );
        }catch (Exception e){
            log.warn("[memory] 用户画像任务投递失败，userId：{}", userId);
        }
    }
}
