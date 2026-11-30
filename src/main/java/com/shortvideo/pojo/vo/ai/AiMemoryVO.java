package com.shortvideo.pojo.vo.ai;


import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiMemoryVO {
    private String profile; //L3 用户画像
    private LocalDateTime profileUpdatedTime; //L3 用户画像更新时间
    private String summary; // L2本会话概要
    private Long coveredUntilId; // L2覆盖的最新消息ID
    private Integer windowCount; // L1 Redis 热窗口里的原文条数
    private Double profileConfidence; // 画像新鲜度 0.20~1.00，前端画衰减条

}
