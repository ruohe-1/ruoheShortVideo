package com.shortvideo.governance;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnectionCommands;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

// redis探活 前端每 15 秒轮询一次，没必要每次都真 PING 一遍 Redis
@Component
@Slf4j
public class RedisHealth {
    private static final long CACHE_MILLIS = 10_000L;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private volatile boolean lastUp = true;// 上次检查 Redis 是否正常
    private volatile long checkedAt = 0L;// 上次检查时间

    public boolean isUp(){
        long now = System.currentTimeMillis();
        if(now - checkedAt < CACHE_MILLIS){
            // 10 秒内返回上次检查结果
            return lastUp;
        }
        try{
            String pong = stringRedisTemplate.execute((RedisCallback<String>) RedisConnectionCommands::ping);
            lastUp = "PONG".equalsIgnoreCase(pong);
        }catch (Exception e){
            lastUp = false;
            log.warn("[health] Redis 探活失败：{}", e.getMessage());
        }
        checkedAt = now;
        return lastUp;
    }
}
