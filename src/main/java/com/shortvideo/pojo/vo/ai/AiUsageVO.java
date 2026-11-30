package com.shortvideo.pojo.vo.ai;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 前端展示AI用量情况
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiUsageVO {
    private Long todayTokens; // 今日使用量
    private int dailyLimit; // 每日限额
    private Long remaining; // 剩余量
}
