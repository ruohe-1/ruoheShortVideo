package com.shortvideo.pojo.dto.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import jakarta.validation.Valid;
import lombok.Data;

// AI消息反馈DTO
@Data
public class MessageFeedbackDTO {
    private Long conversationId; // 会话ID
    @NotNull(message = "feedback 不能为空")
    @Min(value = -1, message = "feedback 只能是 -1 / 0 / 1")
    @Max(value = 1, message = "feedback 只能是 -1 / 0 / 1")
    private Integer feedback; // 反馈 1表示点赞 -1表示踩 0表示无反馈
    private String reason; // 反馈原因 只有反馈为-1时才需要填写原因
}
