package com.shortvideo.pojo.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KnowledgeUpsertDeleteDTO {
    private String source; // Literal["video","doc"]
    private String sourceId;
}
