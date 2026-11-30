package com.shortvideo.consumer;


import com.shortvideo.client.PythonMemoryClient;
import com.shortvideo.config.RabbitMQConfig;
import com.shortvideo.mapper.AiConversationSummaryMapper;
import com.shortvideo.mapper.AiUserProfileMapper;
import com.shortvideo.pojo.dto.ai.AiProfileEvent;
import com.shortvideo.pojo.dto.ai.AiProfileRequestDTO;
import com.shortvideo.pojo.entity.ai.AiConversationSummary;
import com.shortvideo.pojo.entity.ai.AiUserProfile;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

// 记忆 L3：把"最近几个会话的摘要"沉淀成"这个人的长期画像"
@Component
@Slf4j
public class AiProfileConsumer {
    // 最大会话摘要个数 （更早的已经沉淀进旧画像了）
    private static final int MAX_SUMMARIES = 5;
    // 冷却周期（分钟） 同一用户10 分钟内只重新生成一次，不然每轮对话都要跑一次模型
    private static final int COOLDOWN_PERIOD = 10;
    // 失败后的重试时长 防止重试风暴
    private static final int FAIL_COOLDOWN = 1;
    @Autowired
    private AiUserProfileMapper aiUserProfileMapper;
    @Autowired
    private AiConversationSummaryMapper aiConversationSummaryMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate; // 10分钟冷却
    @Autowired
    private PythonMemoryClient pythonMemoryClient;


    @RabbitListener(queues = RabbitMQConfig.AI_PROFILE_QUEUE,concurrency = "1")
    public void onMessage(AiProfileEvent event){
        Long userId = event.getUserId();
        if(userId == null){
            return;
        }
        boolean acquired;
        // 检查冷却期
        try {
            acquired = Boolean.TRUE.equals(
                    // 原子操作，如果键不存在则设置键值对
                    stringRedisTemplate.opsForValue()
                            .setIfAbsent("ai:profile:cooldown:" + userId, "1", Duration.ofMinutes(COOLDOWN_PERIOD))
            );
        } catch (Exception e) {
            // Redis 故障：fail-open，记日志后继续（靠下游超时兜底）
            log.warn("[memory] Redis 冷却检查失败，降级放行 user={}", userId, e);
            acquired = true;
        }
        if (!acquired) {
            log.debug("[memory] 冷却中，跳过 user={}", userId);
            return;
        }
        //1. 查询先前的用户画像
        AiUserProfile aiUserProfile = aiUserProfileMapper.selectByUserId(userId);
        //2. 查询用户历史会话摘要
        List<AiConversationSummary> aiConversationSummaries = aiConversationSummaryMapper.selectRecentByUserId(userId,MAX_SUMMARIES);
        List<String> summaries = new ArrayList<>();
        if(aiConversationSummaries == null || aiConversationSummaries.isEmpty()){
            log.info("用户 {} 没有会话摘要", userId);
            return;
        }
        aiConversationSummaries
                .forEach(summary ->{
            String summaryText = summary.getSummary();
//            if(!userId.equals(summary.getUserId())) return;
            if(summaryText == null || summaryText.isEmpty()) return;
            summaries.add(summaryText);
        });
        if(summaries.isEmpty()){
            log.info("用户 {} 没有会话摘要", userId);
            return;
        }
        AiProfileRequestDTO aiProfileRequestDTO = new AiProfileRequestDTO();
        aiProfileRequestDTO.setPreviousProfile(aiUserProfile == null ? "": aiUserProfile.getProfile());
        aiProfileRequestDTO.setSummaries(summaries);
        //3. 调用AI服务生成用户画像
        try{
            String body = pythonMemoryClient.profile(aiProfileRequestDTO);
            if(body == null || body.isEmpty()){
                log.warn("AI服务返回空响应，用户 {}", userId);
                return;
            }
            AiUserProfile newAiUserProfile = new AiUserProfile(userId, body,null, java.time.LocalDateTime.now(), java.time.LocalDateTime.now());
            aiUserProfileMapper.upsert(newAiUserProfile);
            log.info("[memory] 画像更新 user={} {} 字", userId, body.length());
            // 成功 保持长冷却
        }catch (Exception e){
            try { // 缩短冷却，允许较快重试，但防风暴
                stringRedisTemplate.expire("ai:profile:cooldown:" + userId, Duration.ofMinutes(FAIL_COOLDOWN));
            }catch (Exception ignore) { /* 连 expire 都失败就随它去，靠重投 */ }
            log.warn("调用AI服务生成用户画像失败", e);
        }
    }

}
