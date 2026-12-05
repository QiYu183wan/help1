package com.help.service;

import com.help.common.PageResult;
import com.help.dto.admin.AdminUserResponse;
import com.help.dto.admin.SkillCategoryFormRequest;
import com.help.dto.admin.StatsResponse;
import com.help.dto.request.RequestSummaryResponse;
import com.help.dto.skill.SkillCategoryResponse;

import java.util.List;

public interface AdminService {

    PageResult<AdminUserResponse> users(String keyword, String status, Integer page, Integer size);

    AdminUserResponse updateUserStatus(Long adminId, Long userId, String status);

    PageResult<RequestSummaryResponse> requests(String keyword, String requestType, Long categoryId,
                                                Long regionId, String serviceMode, String status,
                                                Integer page, Integer size);

    StatsResponse stats();

    List<SkillCategoryResponse> listCategories();

    SkillCategoryResponse createCategory(SkillCategoryFormRequest request);

    SkillCategoryResponse updateCategory(Long id, SkillCategoryFormRequest request);
}
