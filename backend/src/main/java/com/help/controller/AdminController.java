package com.help.controller;

import com.help.common.ApiResponse;
import com.help.common.PageResult;
import com.help.dto.admin.AdminUserResponse;
import com.help.dto.admin.SkillCategoryFormRequest;
import com.help.dto.admin.StatsResponse;
import com.help.dto.admin.UpdateUserStatusRequest;
import com.help.dto.announcement.AnnouncementFormRequest;
import com.help.dto.announcement.AnnouncementResponse;
import com.help.dto.report.HandleReportRequest;
import com.help.dto.report.ReportResponse;
import com.help.dto.request.RequestSummaryResponse;
import com.help.dto.skill.SkillCategoryResponse;
import com.help.security.SecurityUtils;
import com.help.service.AdminService;
import com.help.service.AnnouncementService;
import com.help.service.ReportService;
import com.help.service.RequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "管理员", description = "用户、需求、举报、分类、公告与统计（后端双重权限校验）")
public class AdminController {

    private final AdminService adminService;
    private final ReportService reportService;
    private final AnnouncementService announcementService;
    private final RequestService requestService;

    public AdminController(AdminService adminService,
                           ReportService reportService,
                           AnnouncementService announcementService,
                           RequestService requestService) {
        this.adminService = adminService;
        this.reportService = reportService;
        this.announcementService = announcementService;
        this.requestService = requestService;
    }

    @GetMapping("/users")
    @Operation(summary = "分页查询用户")
    public ApiResponse<PageResult<AdminUserResponse>> users(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(adminService.users(keyword, status, page, size));
    }

    @PutMapping("/users/{id}/status")
    @Operation(summary = "禁用或恢复用户账号")
    public ApiResponse<AdminUserResponse> updateUserStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return ApiResponse.ok(adminService.updateUserStatus(
                SecurityUtils.currentUserId(), id, request.getStatus()));
    }

    @GetMapping("/requests")
    @Operation(summary = "查询全部需求（含隐藏/取消）")
    public ApiResponse<PageResult<RequestSummaryResponse>> requests(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String requestType,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) String serviceMode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(adminService.requests(keyword, requestType, categoryId, regionId,
                serviceMode, status, page, size));
    }

    @PostMapping("/requests/{id}/hide")
    @Operation(summary = "隐藏需求")
    public ApiResponse<Void> hideRequest(@PathVariable("id") Long id) {
        requestService.hide(id);
        return ApiResponse.ok();
    }

    @PostMapping("/requests/{id}/restore")
    @Operation(summary = "恢复被隐藏的需求")
    public ApiResponse<Void> restoreRequest(@PathVariable("id") Long id) {
        requestService.restore(id);
        return ApiResponse.ok();
    }

    @GetMapping("/reports")
    @Operation(summary = "分页查询举报")
    public ApiResponse<PageResult<ReportResponse>> reports(
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(reportService.adminList(status, page, size));
    }

    @PutMapping("/reports/{id}/handle")
    @Operation(summary = "处理举报，可选择隐藏需求或禁用用户")
    public ApiResponse<ReportResponse> handleReport(@PathVariable("id") Long id,
                                                    @Valid @RequestBody HandleReportRequest request) {
        return ApiResponse.ok(reportService.handle(SecurityUtils.currentUserId(), id, request));
    }

    @GetMapping("/categories")
    @Operation(summary = "查询全部技能分类（含禁用）")
    public ApiResponse<List<SkillCategoryResponse>> categories() {
        return ApiResponse.ok(adminService.listCategories());
    }

    @PostMapping("/categories")
    @Operation(summary = "新增技能分类")
    public ApiResponse<SkillCategoryResponse> createCategory(
            @Valid @RequestBody SkillCategoryFormRequest request) {
        return ApiResponse.ok(adminService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "编辑技能分类")
    public ApiResponse<SkillCategoryResponse> updateCategory(
            @PathVariable("id") Long id,
            @Valid @RequestBody SkillCategoryFormRequest request) {
        return ApiResponse.ok(adminService.updateCategory(id, request));
    }

    @GetMapping("/announcements")
    @Operation(summary = "查询全部公告（含草稿/下线）")
    public ApiResponse<List<AnnouncementResponse>> announcements() {
        return ApiResponse.ok(announcementService.adminList());
    }

    @PostMapping("/announcements")
    @Operation(summary = "发布公告")
    public ApiResponse<AnnouncementResponse> createAnnouncement(
            @Valid @RequestBody AnnouncementFormRequest request) {
        return ApiResponse.ok(announcementService.create(SecurityUtils.currentUserId(), request));
    }

    @PutMapping("/announcements/{id}")
    @Operation(summary = "编辑公告")
    public ApiResponse<AnnouncementResponse> updateAnnouncement(
            @PathVariable("id") Long id,
            @Valid @RequestBody AnnouncementFormRequest request) {
        return ApiResponse.ok(announcementService.update(id, request));
    }

    @PutMapping("/announcements/{id}/status")
    @Operation(summary = "发布、下线或转为草稿")
    public ApiResponse<AnnouncementResponse> updateAnnouncementStatus(
            @PathVariable("id") Long id,
            @RequestParam String status) {
        return ApiResponse.ok(announcementService.updateStatus(id, status));
    }

    @GetMapping("/stats")
    @Operation(summary = "平台统计看板数据（Redis 缓存 1 分钟）")
    public ApiResponse<StatsResponse> stats() {
        return ApiResponse.ok(adminService.stats());
    }
}
