package com.shortvideo.pojo.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DanmakuBlockWord {
    private Long id;
    private Long userId;
    private String word;
    private LocalDateTime createdTime;
}
