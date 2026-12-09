package com.shortvideo.pojo.vo.video;


import lombok.Data;

import java.time.LocalDateTime;

// 精选页卡片
@Data
public class FeaturedVideoVO {
    private Long videoId;
    private Long userId;
    private String nickName; // 用户昵称
    private String title;
    private String description; // 视频描述
    private String tags; // 视频标签
    private String coverUrl; // 封面
    private String playUrl;
    private Integer duration; //秒，卡片右下角显示 mm:ss
    private Integer likeCount; // 左下角点赞数
    private Integer type; // 1视频 2图文
    private String images; // 图文 JSON 数组字符串
    private Long categoryId; // 推荐池里按类别筛要用
    private LocalDateTime createdTime;
}
