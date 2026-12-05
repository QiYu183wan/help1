package com.help.controller;

import com.help.common.ApiResponse;
import com.help.dto.auth.LoginRequest;
import com.help.dto.auth.RefreshRequest;
import com.help.dto.auth.RegisterRequest;
import com.help.dto.auth.TokenResponse;
import com.help.dto.auth.UserSummary;
import com.help.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "认证", description = "注册、登录、刷新令牌与当前用户")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "注册并自动登录")
    public ApiResponse<TokenResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "账号密码登录")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "使用 refreshToken 换取新的令牌对")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request.getRefreshToken()));
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前登录用户摘要")
    public ApiResponse<UserSummary> me() {
        return ApiResponse.ok(authService.currentUser());
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录（无状态 JWT，由前端清除令牌）")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok();
    }
}
