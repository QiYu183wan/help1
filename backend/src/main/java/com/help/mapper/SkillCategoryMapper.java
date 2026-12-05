package com.help.mapper;

import com.help.entity.SkillCategory;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SkillCategoryMapper {

    List<SkillCategory> findAllEnabled();

    List<SkillCategory> findAll();

    SkillCategory findById(@Param("id") Long id);

    int insert(SkillCategory category);

    int update(SkillCategory category);

    int countByCodeExcludingId(@Param("code") String code, @Param("excludeId") Long excludeId);

    int countByNameExcludingId(@Param("name") String name, @Param("excludeId") Long excludeId);
}
