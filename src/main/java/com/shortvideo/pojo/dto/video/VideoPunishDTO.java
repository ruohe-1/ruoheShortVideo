package com.shortvideo.pojo.dto.video;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VideoPunishDTO {
//    @NotBlank(message = "视频地址不能为空") 图文没有 videoUrl，改成 service 里按 type 校验
    private String videoUrl;
    @NotBlank(message = "标题不能为空")
    private String title;
    private String description;
    private String tags;          // 逗号分隔：旅行,海边,vlog
    private Long categoryId;
    private Integer duration;
    private Integer type;// 1 视频 2 图文，空按 1
    private List<String> images;       // 图文必填 1~9 张
    //AI 文案任务 id（可空：用户没等 AI 或 AI 失败时就没有）
    private String taskId;
    //配乐
    private Long musicId; // 曲库 id，null 表示不用配乐
    private Integer musicStartMs; // 音乐开始时间
    private BigDecimal musicRate; //  音乐倍速 0.50~2.00
}
