package com.shortvideo.governance;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;

// 定时任务分布式执行 同一个任务在任意时刻只有一个实例真正执行。
// 锁只是 省资源+防重复 任务本身幂等得靠顺序号+覆盖写？
@Slf4j
@Component
public class ScheduledLocker {

    public static final String JOB_LOCK_PREFIX = "job:lock:";

    @Autowired
    private RedisLock redisLock;

    public void runOnce(String name, Duration ttl,Runnable task){
        String key = JOB_LOCK_PREFIX + name;
        String token = redisLock.tryLock(key, ttl);
        if(token == null){
            log.debug("[job] {} 已被其他实例持有，跳过", name);
            return;
        }
        try{
            task.run();
        }catch (Exception e){
            // 定时任务不能把异常抛给调度线程，否则下一轮可能直接不跑了
            log.error("[job] {} 执行失败", name, e);
        }finally {
            redisLock.unlock(key, token);
        }
    }
}
