package com.shortvideo.pojo.dto.danmaku;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


// 弹幕事件
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DanmakuEvent {
    private Long videoId;
    private Long userId;
    private String content;
    private Integer timeMs;
    private String color; // 弹幕颜色 rgb格式
    private Integer position; // 弹幕位置 0滚动 1顶部 2底部
    private String clientMsgId; // 客户端生成的弹幕消息id MQ重投兜底
    private LocalDateTime createdTime;   // 生产端取时间，避免消费延迟导致时间漂移
}
