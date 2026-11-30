package com.shortvideo.pojo.dto.ai;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RegenerateDTO {
    private Long conversationId;
    private Long regenerateMessageId; // 需要重试的消息ID
    private Long userId;
}
