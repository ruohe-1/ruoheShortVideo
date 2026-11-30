package com.shortvideo.pojo.dto.ai;


import lombok.Data;

import java.util.List;

// AI 长期用户画像请求参数
@Data
public class AiProfileRequestDTO {
    private String previousProfile;
    private List<String> summaries;
}
