package com.help.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.help.common.CacheKeys;
import com.help.dto.skill.SkillCategoryResponse;
import com.help.entity.SkillCategory;
import com.help.mapper.SkillCategoryMapper;
import com.help.service.CacheService;
import com.help.service.SkillService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
public class SkillServiceImpl implements SkillService {

    private static final Duration TTL = Duration.ofMinutes(30);

    private final SkillCategoryMapper skillCategoryMapper;
    private final CacheService cacheService;

    public SkillServiceImpl(SkillCategoryMapper skillCategoryMapper, CacheService cacheService) {
        this.skillCategoryMapper = skillCategoryMapper;
        this.cacheService = cacheService;
    }

    @Override
    public List<SkillCategoryResponse> listEnabledCategories() {
        Optional<List<SkillCategoryResponse>> cached =
                cacheService.get(CacheKeys.CATEGORIES, new TypeReference<>() {
                });
        if (cached.isPresent()) {
            return cached.get();
        }
        List<SkillCategoryResponse> rows = skillCategoryMapper.findAllEnabled().stream()
                .map(this::toResponse)
                .toList();
        cacheService.set(CacheKeys.CATEGORIES, rows, TTL);
        return rows;
    }

    private SkillCategoryResponse toResponse(SkillCategory category) {
        return SkillCategoryResponse.builder()
                .id(category.getId())
                .code(category.getCode())
                .name(category.getName())
                .description(category.getDescription())
                .status(category.getStatus())
                .sortOrder(category.getSortOrder())
                .build();
    }
}
