package com.help.controller;

import com.help.common.ApiResponse;
import com.help.dto.user.AvailableSlotResponse;
import com.help.dto.user.PublicProfileResponse;
import com.help.dto.user.SkillResponse;
import com.help.dto.user.UpdateProfileRequest;
import com.help.dto.user.UpdateSkillsRequest;
import com.help.dto.user.UpdateSlotsRequest;
import com.help.dto.user.UserProfileResponse;
import com.help.security.SecurityUtils;
import com.help.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "用户", description = "个人资料、技能标签与可用时间")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "获取我的完整资料（含邮箱、手机号）")
    public ApiResponse<UserProfileResponse> myProfile() {
        return ApiResponse.ok(userService.getMyProfile(SecurityUtils.currentUserId()));
    }

    @PutMapping("/me")
    @Operation(summary = "更新我的资料")
    public ApiResponse<UserProfileResponse> updateMyProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(userService.updateMyProfile(SecurityUtils.currentUserId(), request));
    }

    @GetMapping("/{id}/profile")
    @Operation(summary = "查看用户公开主页（不返回敏感信息）")
    public ApiResponse<PublicProfileResponse> publicProfile(@PathVariable("id") Long id) {
        return ApiResponse.ok(userService.getPublicProfile(id));
    }

    @GetMapping("/me/skills")
    @Operation(summary = "获取我的技能标签")
    public ApiResponse<List<SkillResponse>> mySkills() {
        return ApiResponse.ok(userService.getSkills(SecurityUtils.currentUserId()));
    }

    @PutMapping("/me/skills")
    @Operation(summary = "整体替换我的技能标签")
    public ApiResponse<List<SkillResponse>> replaceMySkills(@Valid @RequestBody UpdateSkillsRequest request) {
        return ApiResponse.ok(userService.replaceSkills(SecurityUtils.currentUserId(), request.getSkills()));
    }

    @GetMapping("/me/available-times")
    @Operation(summary = "获取我的可用时间")
    public ApiResponse<List<AvailableSlotResponse>> myAvailableTimes() {
        return ApiResponse.ok(userService.getAvailableSlots(SecurityUtils.currentUserId()));
    }

    @PutMapping("/me/available-times")
    @Operation(summary = "整体替换我的可用时间")
    public ApiResponse<List<AvailableSlotResponse>> replaceMyAvailableTimes(
            @Valid @RequestBody UpdateSlotsRequest request) {
        return ApiResponse.ok(userService.replaceAvailableSlots(SecurityUtils.currentUserId(), request.getSlots()));
    }
}
