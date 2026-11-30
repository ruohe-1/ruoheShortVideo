package com.shortvideo.pojo.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


// MQ 消息体：只带"哪个会话需要更新摘要"，具体内容消费者自己去库里取
// 这样队列消息很小，也不用担心消息里的文本和数据库不一致
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiSummaryEvent {
    private Long conversationId;
    private Long userId;
}
