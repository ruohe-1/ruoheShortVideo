package com.shortvideo.pojo.dto.ai;


import lombok.Data;


// AI对话里的一条消息DTO
// role: user / assistant，没有 system —— 防止前端伪造系统提示词
@Data
public class AssistantMessageDTO {
    private String role;
    private String content;
}
