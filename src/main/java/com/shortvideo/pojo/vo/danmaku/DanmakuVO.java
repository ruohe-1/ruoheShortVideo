package com.shortvideo.pojo.vo.danmaku;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 弹幕VO
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DanmakuVO {
    private Long id;
    private String content;
    private Integer timeMs;
    private String color; // 弹幕颜色 rgb格式
    private Integer position; // 弹幕位置 0滚动 1顶部 2底部
    private Long userId;
    private String nickName;
}
