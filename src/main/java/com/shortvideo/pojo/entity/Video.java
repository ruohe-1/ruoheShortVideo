package com.shortvideo.pojo.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 视频信息表
 */
@Data
public class Video {
    private Long id;
    private Long userId;             // 发布者ID
    private Long categoryId;
    private String title;
    private String description;
    private String tags; // 标签
    private String playUrl;
    private String coverUrl;
    private Integer duration;        // 视频时长（秒）
    private Integer type; // 1:视频 2: 图文
    private String images; // 图文图片 JSON 数组，最多 9 张（视频为 null）
    private Long playCount;
    private Long likeCount;
    private Long commentCount;
    private Long shareCount;
    private Long musicId; // 音乐ID
    private Integer musicStartMs; // 音乐开始时间（毫秒） 用于截取音乐
    private BigDecimal musicRate; // 音乐播放速率
    private Integer status;          // 0转码中 1正常 2审核中 3下架
    private Long handlerId;          // 审核人ID
    private LocalDateTime createdTime;
}
