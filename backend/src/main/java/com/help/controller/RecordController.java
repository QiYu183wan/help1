package com.help.controller;

import com.help.common.ApiResponse;
import com.help.common.PageResult;
import com.help.dto.record.HelpRecordResponse;
import com.help.dto.review.CreateReviewRequest;
import com.help.dto.review.ReviewResponse;
import com.help.security.SecurityUtils;
import com.help.service.RecordService;
import com.help.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/records")
@Tag(name = "互助记录", description = "确认完成与双向评价")
public class RecordController {

    private final RecordService recordService;
    private final ReviewService reviewService;

    public RecordController(RecordService recordService, ReviewService reviewService) {
        this.recordService = recordService;
        this.reviewService = reviewService;
    }

    @GetMapping
    @Operation(summary = "我的互助记录")
    public ApiResponse<PageResult<HelpRecordResponse>> mine(
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(recordService.listMine(SecurityUtils.currentUserId(), status, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "互助记录详情")
    public ApiResponse<HelpRecordResponse> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(recordService.getDetail(id, SecurityUtils.currentUserId()));
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "确认互助完成（双方都确认后自动完成）")
    public ApiResponse<HelpRecordResponse> confirm(@PathVariable("id") Long id) {
        return ApiResponse.ok(recordService.confirm(id, SecurityUtils.currentUserId()));
    }

    @PostMapping("/{id}/reviews")
    @Operation(summary = "评价互助对象（每方一次）")
    public ApiResponse<ReviewResponse> review(@PathVariable("id") Long id,
                                              @Valid @RequestBody CreateReviewRequest request) {
        return ApiResponse.ok(reviewService.create(SecurityUtils.currentUserId(), id, request));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "查看本次互助的评价")
    public ApiResponse<List<ReviewResponse>> reviews(@PathVariable("id") Long id) {
        return ApiResponse.ok(reviewService.listByRecord(id, SecurityUtils.currentUserId()));
    }
}
