package com.help.controller;

import com.help.common.ApiResponse;
import com.help.common.PageResult;
import com.help.dto.request.RequestDetailResponse;
import com.help.dto.request.RequestFormRequest;
import com.help.dto.request.RequestSummaryResponse;
import com.help.security.SecurityUtils;
import com.help.service.RequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
@Tag(name = "互助需求", description = "发布、编辑、取消、搜索与详情")
public class RequestController {

    private final RequestService requestService;

    public RequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    @Operation(summary = "分页搜索需求（游客可访问）")
    public ApiResponse<PageResult<RequestSummaryResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String requestType,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) String serviceMode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(requestService.search(keyword, requestType, categoryId, regionId,
                serviceMode, status, sort, page, size));
    }

    @GetMapping("/mine")
    @Operation(summary = "我的需求")
    public ApiResponse<PageResult<RequestSummaryResponse>> mine(
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(requestService.myRequests(SecurityUtils.currentUserId(), status, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "需求详情（游客可访问，隐藏/取消的需求仅发布者和管理员可见）")
    public ApiResponse<RequestDetailResponse> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(requestService.getDetail(id, SecurityUtils.optionalUserId(),
                SecurityUtils.isAdmin()));
    }

    @PostMapping
    @Operation(summary = "发布需求")
    public ApiResponse<RequestDetailResponse> create(@Valid @RequestBody RequestFormRequest request) {
        return ApiResponse.ok(requestService.create(SecurityUtils.currentUserId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑需求（仅待匹配状态）")
    public ApiResponse<RequestDetailResponse> update(@PathVariable("id") Long id,
                                                     @Valid @RequestBody RequestFormRequest request) {
        return ApiResponse.ok(requestService.update(SecurityUtils.currentUserId(), id, request));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "取消自己的需求")
    public ApiResponse<Void> cancel(@PathVariable("id") Long id) {
        requestService.cancel(SecurityUtils.currentUserId(), id);
        return ApiResponse.ok();
    }
}
