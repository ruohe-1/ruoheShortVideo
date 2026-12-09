package com.shortvideo.task;


import com.shortvideo.governance.ScheduledLocker;
import com.shortvideo.mapper.AiUserProfileMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

// AI用户画像衰减任务
// 每天凌晨跑一次：把"很久没更新"的画像置信度往下压，压到 0.30 以下就不再参与回答
@Component
@Slf4j
public class AiProfileDecayTask {


    @Autowired
    private AiUserProfileMapper aiUserProfileMapper;
    @Autowired
    private ScheduledLocker scheduledLocker;

//    @Scheduled(cron = "0 10 3 * * ? ") // 每天凌晨3:10执行
//    public void decay(){
//        try {
//            int rows = aiUserProfileMapper.decayAll();
//            log.info("[memory] 画像衰减完成，影响 {} 条", rows);
//        }catch (Exception e ){
//            log.error("[memory] 画像衰减失败", e);
//        }
//    }
    @Scheduled(cron = "0 10 3 * * ? ") // 每天凌晨3:10执行
    public void decay(){
       scheduledLocker.runOnce("decay", Duration.ofMinutes(30),this::deRefresh);
    }
    public void deRefresh(){
        try {
            int rows = aiUserProfileMapper.decayAll();
            log.info("[memory] 画像衰减完成，影响 {} 条", rows);
        }catch (Exception e ){
            log.error("[memory] 画像衰减失败", e);
        }
    }
}
