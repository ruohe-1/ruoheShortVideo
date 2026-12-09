package com.shortvideo.pojo.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


// 弹幕实体类
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Danmaku {
    private Long id;
    private Long videoId;
    private Long userId;
    private String content; // 弹幕内容(前端限30 留余量)
    private Integer timeMs; // 弹幕显示时间，单位毫秒
    private String color; // 弹幕颜色 rgb格式
    private Integer position;// 弹幕位置 0滚动 1顶部 2底部
    private Integer status; // 1正常 0隐蔽
    private String clientMsgId; // 客户端生成的弹幕消息id MQ重投兜底
    private LocalDateTime createdTime;

}
