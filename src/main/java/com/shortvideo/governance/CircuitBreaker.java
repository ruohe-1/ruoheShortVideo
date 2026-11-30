package com.shortvideo.governance;


import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/* 熔断器 （内存版，单实例够用；多实例各自熔断，误差可接受）
状态机:
CLOSED -正常放行 累计连续失败次数
OPEN -全拒 等冷却时间到
HAL_OPEN -冷却结束 只放一个请求进去试探
            成功则转CLOSED(失败计数清零) 失败则转OPEN(重新计时)

 */
@Component
@Slf4j
public class CircuitBreaker {
    //python 内部接口各一个熔断器 互不牵连
    public static final String PYTHON_AI = "python-ai"; // /assistant/chat/stream
    public static final String PYTHON_MEMORY = "python-memory"; // /internal/summary、/internal/profile
    public static final String PYTHON_KNOWLEDGE = "python-knowledge"; // /internal/knowledge/*

    // 连续失败几次开闸
    private static final int FAILURE_THRESHOLD = 3;
    // 开闸后持续多久(期间全拒)
    private static final long OPEN_MILLIS = 30_000L;
    // 半开探测请求最多占多久 占着不回来就重新放一个，避免永久卡死
    private static final long PROBE_MILLIS = 120_000L;

    public enum State {
        CLOSED,
        OPEN,
        HAL_OPEN
    }
    private static class Slot {
        int failures; // 连续失败计数
        State state = State.CLOSED; // 当前状态 默认 CLOSED
        long openUntil; // OPEN状态下的 "冷却截止时间戳"
        boolean probeInFlight; // HALF_OPEN 下是否有探测请求在进行
        long probeStart; // 探测请求的开始时间，用于判断是否超 PROBE_MILLIS
    }
    // 多线程环境下安全地按 name 存取 Slot
    private final Map<String,Slot> slots = new ConcurrentHashMap<>();

    private Slot slot(String name){
        return slots.computeIfAbsent(name,k->new Slot());
    }
    //放行判定 返回false按降级处理 不打网络请求 HALF_OPEN 只放一个请求过，其余继续拒 —— 这是防止"刚恢复就被打满"
    public boolean allow(String name){
        Slot s = slot(name);
        synchronized(s){
            long now = System.currentTimeMillis();
            if(s.state == State.CLOSED){ // 闸门关闭状态
                return true;
            }
            if(s.state == State.OPEN){ // 闸门开启状态
                if(now < s.openUntil){ // 冷却时间没到
                    return false;
                }
                //冷却时间到了 转半开 先放探测请求
                s.state = State.HAL_OPEN;
                s.probeInFlight = true;
                s.probeStart = now;
                return true;
            }
            // 闸门半开状态
            if(!s.probeInFlight || now - s.probeStart > PROBE_MILLIS){ // 没有探测请求或者探测请求超时 重新发送一个请求
                s.probeInFlight = true;
                s.probeStart = now;
                return true;
            }
            return false;
        }
    }
    // 调用成功 清零失败次数 恢复放行
    public void onSuccess(String name){
        Slot s = slot(name);
        synchronized (s){
           if(s.state != State.CLOSED){
               log.info("[circuit] {} 恢复 → CLOSED", name);
           }
           s.state = State.CLOSED;
           s.failures = 0;
           s.probeInFlight = false;
        }
    }
    //调用失败 累加失败次数 够了就开闸
    public void onFailure(String name){
        Slot s = slot(name);
        synchronized (s){
            s.probeInFlight = false;
            if(s.state == State.HAL_OPEN){
                // 试探也失败了 直接返回open再等一轮
                open(s);
                log.warn("[circuit] {} 试探失败 → OPEN", name);
                return;
            }
            s.failures++;
            if(s.failures >= FAILURE_THRESHOLD){
                open(s);
                log.warn("[circuit] {} 连续失败 {} 次 → OPEN {}s", name, s.failures, OPEN_MILLIS / 1000);
            }
        }
    }
    // 开闸
    private void open(Slot s){
        s.state = State.OPEN;
        s.openUntil = System.currentTimeMillis() + OPEN_MILLIS;
        s.failures = FAILURE_THRESHOLD;
        s.probeInFlight = false;
    }
    // 给/health 用的快照 返回新map 调用方修改不会改变内部状态
    public Map<String,Object> status(String name){
        Slot s = slot(name);
        synchronized (s){
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("state",s.state.name());
            m.put("failures",s.failures);
            m.put("openForMs",s.state == State.OPEN ?
                    Math.max(0L,s.openUntil-System.currentTimeMillis()): 0L);
            return m;
        }
    }
    // 演示用 直接打开闸门
    public void forceOpen(String name){
        Slot s = slot(name);
        synchronized(s){
            open(s);
        }
    }
    //演示用 强制关闭闸门
    public void reset(String name){
        onSuccess(name);
    }
}
