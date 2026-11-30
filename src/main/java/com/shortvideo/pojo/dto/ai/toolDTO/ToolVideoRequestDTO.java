package com.shortvideo.pojo.dto.ai.toolDTO;


import lombok.Data;

// python agent调用[视频详情/热榜/我的数据]三类工具时的参数
// userId由java透传回来 只用于“只看过审视频”和取本人数据，永远不由模型填写
@Data
public class ToolVideoRequestDTO {
    private Long videoId;
    private Integer limit; // 最多几条
    private Long userId; // 用户ID
}
