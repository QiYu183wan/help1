package com.help.controller;

import com.help.common.ApiResponse;
import com.help.dto.region.RegionResponse;
import com.help.service.RegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/regions")
@Tag(name = "区域", description = "社区/区域公开查询")
public class RegionController {

    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping
    @Operation(summary = "查询全部社区/区域")
    public ApiResponse<List<RegionResponse>> regions() {
        return ApiResponse.ok(regionService.listRegions());
    }
}
