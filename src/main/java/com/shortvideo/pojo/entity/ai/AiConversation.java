package com.shortvideo.pojo.entity.ai;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


// AI会话表
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiConversation {
    private Long id;
    private Long userId;
    private String title; //会话标题
    private String summary; // L2滚动摘要
    private Integer msgCount; // 消息数量
    private LocalDateTime lastMsgTime; // 最后一条消息时间
    private Integer deleted;// 软删除 0未删1已删
    private LocalDateTime createdTime;
}
