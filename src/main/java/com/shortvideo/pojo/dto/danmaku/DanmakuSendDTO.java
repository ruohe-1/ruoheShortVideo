package com.shortvideo.pojo.dto.danmaku;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DanmakuSendDTO {

    @NotNull(message = "视频Id不能为空")
    private Long videoId;

    @NotNull(message = "弹幕内容不能为空")
    @Size(max = 30,message = "弹幕最多30个字")
    private String content;

    @NotNull(message = "时间点不能为空")
    @Min(value = 0,message = "时间点不合法")
    private Integer timeMs;

    private String color; // 不传默认白色
    private Integer position;// 不传默认滚动

    @NotBlank(message = "clientMsgId不能为空")
    private String clientMsgId; // 前端生成的幂等键
}
