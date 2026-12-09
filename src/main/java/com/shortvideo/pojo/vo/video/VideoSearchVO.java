package com.shortvideo.pojo.vo.video;


import lombok.Data;

import java.time.LocalDateTime;

@Data
public class VideoSearchVO {
    private Long videoId;
    private Long userId;
    private String nickName;
    private Long likeCount;
    private Integer type; // 1 视频 2 图文
    private String images; // 图文图片 JSON 数组，视频为 null
    private String playUrl;
    private String coverUrl;
    private Long duration;
    private String title;
    private Boolean isLiked;
    private Long musicId; // 音乐ID
    private String musicName; // 音乐名称
    private LocalDateTime createdTime;
}
