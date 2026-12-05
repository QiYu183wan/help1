package com.help.service;

import com.help.dto.skill.SkillCategoryResponse;

import java.util.List;

public interface SkillService {

    List<SkillCategoryResponse> listEnabledCategories();
}
