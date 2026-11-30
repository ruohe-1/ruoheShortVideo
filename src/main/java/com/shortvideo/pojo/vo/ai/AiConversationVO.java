package com.shortvideo.pojo.vo.ai;


import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiConversationVO {
    private Long id; // 会话ID
    private String title; // 会话标题
    private Integer msgCount; // 消息数量
    private LocalDateTime lastMsgTime; // 最后一条消息时间
    private LocalDateTime createdTime; // 创建时间
}
