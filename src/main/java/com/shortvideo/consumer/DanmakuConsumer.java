package com.shortvideo.consumer;


import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.mapper.DanmakuMapper;
import com.shortvideo.pojo.dto.danmaku.DanmakuEvent;
import com.shortvideo.pojo.entity.Danmaku;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// 弹幕落库消费者
/*为什么要攒批：弹幕是"高频、单条很小"的写入，一条一条 insert 会把数据库连接打满；
 * 攒到 200 条（或最多等 1 秒）再一条 insert ... values (...),(...) 落库。
 *
 * ACK 时机：收到就 ACK，然后放进内存缓冲。
 *   代价是 JVM 崩掉时缓冲区里那点弹幕会丢（最多 1 秒的量）；
 *   换来的是"不会因为一次 DB 抖动把消息反复重投、越积越多"。
 *   真要一条不丢，就得把 ack 放到 flush 之后并追踪 deliveryTag——为了弹幕不值当。
 */
@Component
@Slf4j
public class DanmakuConsumer {
    // 攒够多少条就立刻落库
    private static final int BATCH_SIZE = 200;

    // 单线程消费 + 单把锁：缓冲区不需要线程安全之外的花活
    private final List<Danmaku> buffer = new ArrayList<>(BATCH_SIZE);
    @Autowired
    private DanmakuMapper danmakuMapper;

    @RabbitListener(queues = RabbitMQConfig.DANMAKU_QUEUE,concurrency = "1")
    public void onMessage(DanmakuEvent event, Message message, Channel channel) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            synchronized (buffer){
                buffer.add(toEntity(event));
                if(buffer.size() >= BATCH_SIZE){
                    flush();
                }
            }
            channel.basicAck(tag, false);
        }catch (Exception e){
            // 这里是"消息本身有问题"或"DB 挂了"：打完整栈，然后重新入队一次
            log.error("[danmaku] 消费失败 videoId={} clientMsgId={}", event.getVideoId(), event.getClientMsgId(), e);
            channel.basicNack(tag,false,true);
        }
    }
    // 兜底：流量小的时候凑不满 200，最多等 1 秒也要落库
    @Scheduled(fixedDelay = 1000)
    public void flushLater(){
        synchronized (buffer){
            if(!buffer.isEmpty()) flush();
        }
    }

    // 调用方必须已经持有 buffer 的锁
    private void flush(){
        if(buffer.isEmpty()) return;
        List<Danmaku> batch = new ArrayList<>(buffer);
        buffer.clear();
        try{
            danmakuMapper.insertBatch(batch);
        }catch (Exception e){
            // 整批失败（比如某条字段超长）：退化成一条一条插，坏一条只丢一条
            log.warn("[danmaku] 批量插入失败，改为逐条插入 batch={}", batch.size(), e);
            for(Danmaku danmaku : batch){
                try {
                    danmakuMapper.insert(danmaku);
                }catch (Exception ex){
                    log.warn("[danmaku] 单条插入失败 clientMsgId={}", danmaku.getClientMsgId(), ex);
                }
            }
        }
    }

    private Danmaku toEntity(DanmakuEvent e) {
        Danmaku d = new Danmaku();
        d.setVideoId(e.getVideoId());
        d.setUserId(e.getUserId());
        d.setContent(e.getContent());
        d.setTimeMs(e.getTimeMs());
        d.setColor(e.getColor());
        d.setPosition(e.getPosition());
        d.setStatus(1);
        d.setClientMsgId(e.getClientMsgId());
        d.setCreatedTime(e.getCreatedTime() == null ? java.time.LocalDateTime.now() : e.getCreatedTime());
        return d;
    }
}
