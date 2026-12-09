package com.shortvideo.pojo.dto.ai;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiAuditRequestDTO {
    private String video_url;
    private String title;
    private String description;
    private Integer duration;
    private List<String> images; // 图片url列表
}
