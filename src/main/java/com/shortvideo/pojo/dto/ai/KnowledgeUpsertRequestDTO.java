package com.shortvideo.pojo.dto.ai;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
推给Python /internal/knowledge/upsert DTO
字段名必须和 Python 的 knowledgeUpsertRequest 一致（Jackson 默认驼峰，正好对上）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class KnowledgeUpsertRequestDTO {
    private String source;      // video / doc
    private String sourceId;    // 视频ID 转成字符串
    private String content;     // Java 拼好的正文
    private String title;
    private Long videoId;
    private String taskId;        // 暂时不填，留字段
    private String authorName;
}
