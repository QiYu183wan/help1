package com.help.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SkillItemRequest {

    @NotNull(message = "技能分类不能为空")
    private Long categoryId;

    @NotBlank(message = "技能标签不能为空")
    @Size(max = 32, message = "技能标签不能超过32个字符")
    private String tag;

    @Pattern(regexp = "BEGINNER|INTERMEDIATE|EXPERT", message = "熟练度只能为 BEGINNER/INTERMEDIATE/EXPERT")
    private String skillLevel;
}
