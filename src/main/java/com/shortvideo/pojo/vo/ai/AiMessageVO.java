package com.shortvideo.pojo.vo.ai;


import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiMessageVO {
    private Long id;
    private String role; //user/assistant
    private String content;
    private String toolData; // 工具轨迹 JSON（含 search_videos 的 artifact），前端据此还原卡片
    private String status; // DONE / FAILED / INTERRUPTED / STREAMING
    private LocalDateTime createdTime;

    private Integer promptTokens;
    private Integer completionTokens;
    private Integer ttftMs;
    private String route;


    private Integer feedback; // 用户反馈：1 有帮助，-1 没帮助，0 未反馈
    private String feedbackReason; // 点踩原因，只在 feedback=-1 时有值
}
