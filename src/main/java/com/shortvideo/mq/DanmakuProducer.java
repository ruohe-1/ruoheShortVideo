package com.shortvideo.mq;


import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.pojo.dto.danmaku.DanmakuEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// 弹幕消息生产者
@Component
@Slf4j
public class DanmakuProducer {
    private final RabbitTemplate rabbitTemplate;

    public DanmakuProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void send(DanmakuEvent event){
        try{
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.DANMAKU_EXCHANGE,
                    RabbitMQConfig.DANMAKU_ROUTING_KEY,
                    event
            );
        }catch (Exception e){
            // MQ 挂了不能把发弹幕这个动作搞成 500：用户的弹幕已经在本地显示了
            log.warn("[danmaku] 投递失败 videoId={} userId={}", event.getVideoId(), event.getUserId(),e);
        }
    }

}
