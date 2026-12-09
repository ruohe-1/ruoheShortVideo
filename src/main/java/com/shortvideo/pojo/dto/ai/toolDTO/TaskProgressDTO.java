package com.shortvideo.pojo.dto.ai.toolDTO;

import lombok.Data;

@Data
public class TaskProgressDTO {
    private String taskId;
    private Integer progress;
    private String msg;
}
