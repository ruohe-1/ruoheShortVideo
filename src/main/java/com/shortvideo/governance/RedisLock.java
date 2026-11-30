package com.shortvideo.governance;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

// redis 分布式锁
// 抢锁：SET key token NX EX ttl  —— 一条命令同时保证「不存在才写」和「过期自动删」
// 释放锁：Lua 比较 token 再 DEL —— 只有锁的持有者才能释放锁，否则会误删其他锁的持有者的重要数据
@Component
@Slf4j
public class RedisLock {
    // 降级时候的 key
    private static final String DEGRADED_TOKEN = "degraded";

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    // 释放锁的 Lua 脚本
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get',KEYS[1]) == ARGV[1]" +
            "then return redis.call('del',KEYS[1])" +
            "else return 0 end",
            Long.class
    );

    //抢锁
    public String tryLock(String key, Duration ttl){
        String token = UUID.randomUUID().toString();
        try {
            Boolean ok = stringRedisTemplate.opsForValue().setIfAbsent(key, token, ttl);
            return Boolean.TRUE.equals(ok) ? token : null;
        }catch (Exception e){
            log.error("抢锁异常，本次降级放行 key={}", key, e);
            return DEGRADED_TOKEN;
        }
    }

    //释放锁
    public void unlock(String key,String token){
        if(token == null || DEGRADED_TOKEN.equals(token)){
            return;
        }
        try {
            stringRedisTemplate.execute(UNLOCK_SCRIPT, List.of(key), token);
        }catch (Exception e){//靠ttl兜底
            log.error("释放锁异常 key={} token={}", key, token, e);
        }
    }

}
