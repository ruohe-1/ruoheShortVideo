package com.shortvideo.governance;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;

@Component
@Slf4j
public class AiQuota {
    private static final String KEY_PREFIX = "ai:quota:day:";

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Value("${ai.quota.daily-tokens:60000}")
    private int dailyLimit;

    public int getDailyLimit(){
        return dailyLimit;
    }

    //今天花了多少token
    public long todayTokens(Long userId){
        if(userId == null){
            return 0L;
        }
        try {
            String now = stringRedisTemplate.opsForValue().get(KEY_PREFIX + userId);
            return now == null ? 0L : Long.parseLong(now);
        }catch (Exception e){
            //失败降级 而不是拒绝
            log.error("[quota] 读取额度失败 userId={}", userId, e);
            return 0L;
        }
    }

    // 判断今天是否限额
    public boolean isOverTodayQuota(Long userId){
        if(userId == null){
            return true;
        }
        try {
            String now = stringRedisTemplate.opsForValue().get(KEY_PREFIX + userId);
            return now != null && Long.parseLong(now) >= dailyLimit;
        }catch (Exception e){
            //失败降级 而不是拒绝
            log.error("[quota] 读取额度失败 userId={}", userId, e);
            return true;
        }
    }

    // 累加今天使用的token
    public void addTokenDays(Long userId, Long tokens){
        if(userId == null || tokens < 0 ){
            return;
        }
        try {
            Long increment = stringRedisTemplate.opsForValue().increment(KEY_PREFIX + userId, tokens);
            if(increment != null && Objects.equals(increment, tokens)){
                stringRedisTemplate.expire(KEY_PREFIX + userId, Duration.ofHours(26));
            }
        }catch (Exception e){
            log.warn("[quota] 累加额度失败 userId={} tokens={}", userId, tokens, e);
        }
    }
}
