package com.help.dto.admin;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SkillCategoryFormRequest {

    @NotBlank(message = "分类编码不能为空")
    @Pattern(regexp = "^[A-Z0-9_]{2,32}$", message = "分类编码需为2-32位大写字母、数字或下划线")
    private String code;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 32, message = "分类名称不能超过32个字符")
    private String name;

    @Size(max = 255, message = "分类描述不能超过255个字符")
    private String description;

    @Pattern(regexp = "ENABLED|DISABLED", message = "分类状态只能为 ENABLED 或 DISABLED")
    private String status;

    @Min(value = 0, message = "排序值不能小于0")
    @Max(value = 999, message = "排序值不能大于999")
    private Integer sortOrder;
}
