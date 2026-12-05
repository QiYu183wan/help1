package com.help.dto.skill;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkillCategoryResponse {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String status;
    private Integer sortOrder;
}
