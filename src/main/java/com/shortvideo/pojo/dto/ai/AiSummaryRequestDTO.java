package com.shortvideo.pojo.dto.ai;


import lombok.Data;

import java.util.List;

// 调用python方摘要接口的入参格式
@Data
public class AiSummaryRequestDTO {
    private String previousSummary; // 上一版摘要（可能为空串）
    private List<AssistantMessageDTO> messages;// 这一批还没进摘要的原文
}
