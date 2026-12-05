package com.help.controller;

import com.help.common.ApiResponse;
import com.help.dto.match.MatchCandidateResponse;
import com.help.dto.match.MatchRequestResponse;
import com.help.security.SecurityUtils;
import com.help.service.MatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/match")
@Tag(name = "匹配建议", description = "基于技能、方式、时间、区域的规则评分与推荐原因")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/requests/{requestId}/candidates")
    @Operation(summary = "为我的需求推荐合适的邻居")
    public ApiResponse<List<MatchCandidateResponse>> candidates(@PathVariable("requestId") Long requestId) {
        return ApiResponse.ok(matchService.candidates(requestId,
                SecurityUtils.currentUserId(), SecurityUtils.isAdmin()));
    }

    @GetMapping("/for-me")
    @Operation(summary = "为我推荐合适的需求")
    public ApiResponse<List<MatchRequestResponse>> forMe() {
        return ApiResponse.ok(matchService.forMe(SecurityUtils.currentUserId()));
    }
}
