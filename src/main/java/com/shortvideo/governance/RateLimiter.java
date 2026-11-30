package com.shortvideo.governance;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

// 令牌桶（Redis + Lua，整个「读 → 补 → 扣 → 写」是一次原子操作）
@Component
@Slf4j
public class RateLimiter {
    /*
    key: rate:bucket:{biz}:{identity}
    hash:
    tokens: 剩余几个令牌
    ts: 上次计算的时间
    每次请求先按过了多少毫秒*每分钟补充量 把桶补满
    够扣就扣并放行 否则拒绝
     */

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    // KEYS[1] 桶 key
    // ARGV[1] 容量 cap
    // ARGV[2] 每分钟补充多少
    // ARGV[3] 当前毫秒
    // ARGV[4] 本次消耗
    // 返回 1 = 放行，0 = 拒绝
    private static final DefaultRedisScript<Long> TOKEN_BUCKET_SCRIPT = new DefaultRedisScript<>(
            "local cap = tonumber(ARGV[1]) " +
            "local perMinute = tonumber(ARGV[2]) " +
            "local now = tonumber(ARGV[3]) " +
            "local cost = tonumber(ARGV[4]) " +
            "if cap == nil or perMinute == nil or cap <= 0 or perMinute <= 0 then return 0 end " +
            "local perMs = perMinute / 60000 " +
            "local v = redis.call('HMGET', KEYS[1], 'tokens', 'ts') " +
            "local tokens = tonumber(v[1]) " +
            "local ts = tonumber(v[2]) " +
            "if tokens == nil then tokens = cap end " +
            "if ts == nil then ts = now end "+
            "local delta = now - ts " +
            "if delta < 0 then delta = 0 end " +
            "tokens = math.min(cap,tokens + delta*perMs) " +
            "local allowed = 0 " +
            "if tokens >= cost then tokens = tokens - cost; allowed = 1 end " +
            "redis.call('HSET',KEYS[1],'tokens',tokens,'ts',now) " +
            "local ttl = math.ceil(cap/perMs) + 60000 " +
            "redis.call('PEXPIRE',KEYS[1],ttl) " +
            "return allowed ",
            Long.class);


    //尝试获取锁
    /*
       @param biz       业务前缀，如 assistant / report
     * @param identity  限流对象，如 userId / IP
     * @param capacity  桶容量（允许的突发量）
     * @param perMinute 每分钟补充多少
     * @param cost      本次消耗几个
     * @return true = 放行
     */
    public boolean tryAcquire(String biz,String identity,int capacity,int perMinute,int cost){
        String key = "rate:bucket:" + biz + ":" + identity;
        try {
            Long allowed = stringRedisTemplate.execute(
                    TOKEN_BUCKET_SCRIPT,
                    List.of(key),
                    String.valueOf(capacity),
                    String.valueOf(perMinute),
                    String.valueOf(System.currentTimeMillis()),
                    String.valueOf(cost));
            return allowed != null && allowed == 1L;
        }catch (Exception e){
            // Redis 挂了不阻塞业务：放行并记一条 error
            log.error("令牌桶执行失败，本次降级放行 biz={} identity={}", biz, identity, e);
            return true;
        }
    }
}
