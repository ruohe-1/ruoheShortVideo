package com.shortvideo.pojo.vo.ai;


import lombok.Data;

// 视频知识VO
/*
RAG建索引用 把一个视频需要进知识库的文本字段一次查出来
 */
@Data
public class VideoKnowledgeVO {
    private Long videoId;
    private String title;
    private String description;
    private String tags;
    private String playUrl;
    private String authorName;
    private String categoryName;
    private String coreText;   // AI 预处理产出的核心文本，可能为 null
    private String taskId;
    private Integer status;// 0转码中 1正常 2审核中 3下架
}
