package com.shortvideo.pojo.vo.video;


import lombok.Data;

// AI工具 读视频文案的返回体
//  前 6 个字段和前端卡片的 CARD_FIELDS 一一对应， 这样 Python 侧可以直接复用 _to_card() 出卡片，不用第二次请求详情
@Data
public class VideoSummaryVO {
    private Long videoId;
    private String title;
    private String coverUrl;
    private String nickName;
    private Long likeCount;
    private Integer duration;

    // 核心文本  AI 从画面/口播里提取的文字（assist_task.core_text），可能为空
    private String coreText;
    //coreText 是否被截断（太长的只给前 3000 字）
    private Boolean truncated;
    // 有没有文案：false 表示纯音乐/纯画面，明确告诉模型别硬编
    private Boolean hasText;
}
