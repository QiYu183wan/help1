package com.help.dto.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UpdateSkillsRequest {

    @NotNull(message = "技能列表不能为空")
    @Size(max = 20, message = "技能标签最多20个")
    @Valid
    private List<SkillItemRequest> skills;
}
