package com.help.mapper;

import com.help.entity.Role;
import org.apache.ibatis.annotations.Param;

public interface RoleMapper {

    Role findByCode(@Param("code") String code);

    Long findIdByCode(@Param("code") String code);
}
