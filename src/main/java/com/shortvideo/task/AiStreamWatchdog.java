package com.shortvideo.task;


import com.shortvideo.mapper.AiMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

//  兜底：实例被 kill 时，它手里的 STREAMING 消息会永远卡着（前端一直转圈） 每分钟扫一次，超过 3 分钟还没收尾的统一标成中断
@Component
@Slf4j
@RequiredArgsConstructor
public class AiStreamWatchdog {
    private final AiMessageMapper aiMessageMapper;

    @Scheduled(fixedDelay = 60_000,initialDelay = 30_000)
    public void sweep(){
        int n = aiMessageMapper.failStale(LocalDateTime.now().minusMinutes(3));
        if (n > 0) log.warn("[ai] 回收 {} 条卡在 STREAMING 的消息", n);
    }
}
