package com.shortvideo.pojo.vo.video;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 推荐流中的视频信息
 */
@Data
public class VideoFeedVO {
    private Long videoId;
    private Long userId;
    private String nickName;
    private String avatarUrl;
    private Long categoryId;
    private String title;
    private String tags;   // 标签，逗号分隔
    private Integer type; // 1 视频 2 图文
    private String images; // 图文图片 JSON 数组，视频为 null
    private String playUrl;
    private String coverUrl;
    private Integer duration;
    private Long likeCount;
    private Boolean isLiked;
    private Boolean isFollowed;
    private Long commentCount;
    private Long shareCount;
    private Long playCount;
    private Long musicId;
    private Integer musicStartMs;
    private BigDecimal musicRate;
    private String musicName;
    private String musicUrl;   // 播放地址（联查 bgm）
    private LocalDateTime createdTime;
}
