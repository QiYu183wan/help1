package com.help.controller;

import com.help.common.ApiResponse;
import com.help.common.PageResult;
import com.help.dto.report.CreateReportRequest;
import com.help.dto.report.ReportResponse;
import com.help.security.SecurityUtils;
import com.help.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "举报", description = "用户提交举报并查看处理进度")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    @Operation(summary = "举报需求或用户")
    public ApiResponse<ReportResponse> create(@Valid @RequestBody CreateReportRequest request) {
        return ApiResponse.ok(reportService.create(SecurityUtils.currentUserId(), request));
    }

    @GetMapping("/mine")
    @Operation(summary = "我提交的举报")
    public ApiResponse<PageResult<ReportResponse>> mine(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(reportService.listMine(SecurityUtils.currentUserId(), page, size));
    }
}
