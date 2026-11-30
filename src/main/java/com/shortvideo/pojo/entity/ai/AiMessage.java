package com.shortvideo.pojo.entity.ai;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// AI消息表
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiMessage {
    private Long id;
    private Long conversationId; // 所属会话ID
    private Long userId; //关联用户ID
    private String role; // 角色  user/assistant/tool
    private String content; // 消息内容
    private String toolData;// 工具轨迹 JSON：给前端还原"工具气泡 + 视频卡片"，不参与模型上下文
    private Integer feedback; // 用户反馈：1 有帮助，-1 没帮助，0 未反馈
    private String feedbackReason; // 点踩原因，只在 feedback=-1 时有值
    private String status; // 消息状态 STREAMING/DONE/FAILED/INTERRUPTED
    private String model; // 模型名称
    private String route; // 回答来源  agent=大模型生成（可带工具），rule=L0 规则直答（没花模型额度）
    private Integer promptTokens; // 输入token数
    private Integer completionTokens; // 输出token数
    private Integer ttftMs; // 首字延迟 ms
    private String finishReason; // 结束原因
    private String traceId; // 跟踪ID
    private String clientMsgId; // 客户端消息ID
    private LocalDateTime createdTime;
}
