package com.shortvideo.pojo.entity.ai;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


// AI 用户长期画像表（L3）：一个人一条，跨会话
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiUserProfile {
    private Long userId; // 用户ID
    private String profile; // 用户画像
    private BigDecimal confidence; // 置信度 0.20~1.00，越低越"旧"
    private LocalDateTime decayedTime; // 上次衰减结算时间（避免一天内被反复扣）
    private LocalDateTime updatedTime; // 更新时间
}
