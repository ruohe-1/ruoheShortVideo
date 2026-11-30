package com.shortvideo.pojo.dto.ai.toolDTO;


import lombok.Data;
// python agent调用工具时的参数
// /internal/tool/searchVideos
// userId是由java端透传回来的，用于限制工具的调用权限
@Data
public class ToolSearchRequestDTO {
    private String keyword; // 搜索关键词
    private Integer limit; // 最多返回几条
    private Long userId; // 用户ID，用于权限控制
}
