package com.shortvideo.pojo.dto.ai;


import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

// 前端 -> java请求体
@Data
public class AssistantChatRequestDTO {
    // 为空是新建会话 Java 会把新id放在meta事件里回传
    private Long conversationId;

    //前端生成的 UUID，用于 uk_client 幂等；可以不传
    private String clientMsgId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)// 只用于读，不会反序列化(转成java对象) 只能序列化到python/前端
    private Long userId; //后端解析传

    @NotBlank(message = "消息不能为空")
    @Size(max = 2000,message = "单条消息不能超过2000字")
    private String message;
    //最近几轮对话，前端只传 role + content 后续由java从数据库带
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<AssistantMessageDTO> history;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String summary;// 摘要
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String profile; // 用户长期画像
    // 画像置信度，只由 Java 填，模型改不了
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Double profileConfidence;

}
