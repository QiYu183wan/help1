package com.help.controller;

import com.help.common.ApiResponse;
import com.help.dto.skill.SkillCategoryResponse;
import com.help.service.SkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
@Tag(name = "技能分类", description = "公开技能分类查询")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping("/categories")
    @Operation(summary = "查询启用的技能分类")
    public ApiResponse<List<SkillCategoryResponse>> categories() {
        return ApiResponse.ok(skillService.listEnabledCategories());
    }
}
