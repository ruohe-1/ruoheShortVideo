package com.shortvideo.pojo.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ConversationRenameDTO {
    @NotBlank
    @Size(min = 1, max = 20, message = "名称长度在1-20个字符之间")
    private String title;
}
