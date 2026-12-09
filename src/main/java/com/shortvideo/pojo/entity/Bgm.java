package com.shortvideo.pojo.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 音乐库
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Bgm {
    private Long id;
    private String name;
    private String artist; // 作者/来源
    private String url; // 音乐地址
    private Integer durationMs;
    private String coverUrl;
    private Integer status;     // 1 上架 0 下架
    private Long uploaderId;    // 上传的管理员
    private LocalDateTime createdTime;
}
