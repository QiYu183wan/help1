package com.help.mapper;

import com.help.dto.user.SkillItemRequest;
import com.help.entity.UserSkill;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserSkillMapper {

    List<UserSkill> findByUserId(@Param("userId") Long userId);

    List<UserSkill> findByUserIds(@Param("userIds") List<Long> userIds);

    int deleteByUserId(@Param("userId") Long userId);

    int insertBatch(@Param("userId") Long userId, @Param("list") List<SkillItemRequest> list);
}
