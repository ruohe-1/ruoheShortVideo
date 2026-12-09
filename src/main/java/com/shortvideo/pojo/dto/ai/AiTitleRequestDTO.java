package com.shortvideo.pojo.dto.ai;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiTitleRequestDTO {
    private String video_url; // 视频地址
    private Integer max_retries; // 最大重试次数
    //Python 侧字段名是 task_id，Jackson 默认会输出 taskId，必须显式指定
    @JsonProperty("task_id")
    private String taskId; // 任务ID 进度回传用
}
