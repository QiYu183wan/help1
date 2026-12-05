package com.help.controller;

import com.help.common.ApiResponse;
import com.help.dto.announcement.AnnouncementResponse;
import com.help.service.AnnouncementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")
@Tag(name = "公告", description = "公开公告列表")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    @Operation(summary = "查询已发布公告（游客可访问，Redis 缓存 10 分钟）")
    public ApiResponse<List<AnnouncementResponse>> list() {
        return ApiResponse.ok(announcementService.listPublished());
    }
}
