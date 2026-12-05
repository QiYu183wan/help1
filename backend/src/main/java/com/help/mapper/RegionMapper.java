package com.help.mapper;

import com.help.entity.Region;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface RegionMapper {

    List<Region> findAll();

    Region findById(@Param("id") Long id);
}
