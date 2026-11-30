package com.shortvideo.pojo.entity.ai;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// AI概要表
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiConversationSummary {
    private Long conversationId; // 会话ID
    private Long userId; // 用户ID
    private String summary; // 概要
    private Long coveredUntilId;//"已概括到哪条 ai_message.id 水位线
    private LocalDateTime updatedTime; // 更新时间
}
