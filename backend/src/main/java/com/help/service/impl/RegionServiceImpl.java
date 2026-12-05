package com.help.service.impl;

import com.help.dto.region.RegionResponse;
import com.help.mapper.RegionMapper;
import com.help.service.RegionService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RegionServiceImpl implements RegionService {

    private final RegionMapper regionMapper;

    public RegionServiceImpl(RegionMapper regionMapper) {
        this.regionMapper = regionMapper;
    }

    @Override
    public List<RegionResponse> listRegions() {
        return regionMapper.findAll().stream()
                .map(region -> RegionResponse.builder()
                        .id(region.getId())
                        .name(region.getName())
                        .city(region.getCity())
                        .description(region.getDescription())
                        .build())
                .toList();
    }
}
