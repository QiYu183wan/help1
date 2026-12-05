package com.help.controller;

import com.help.common.ApiResponse;
import com.help.common.PageResult;
import com.help.dto.invitation.CreateInvitationRequest;
import com.help.dto.invitation.InvitationResponse;
import com.help.dto.invitation.RejectInvitationRequest;
import com.help.dto.record.HelpRecordResponse;
import com.help.security.SecurityUtils;
import com.help.service.InvitationService;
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

@RestController
@RequestMapping("/api")
@Tag(name = "邀约", description = "发起、接受、拒绝与撤回邀约")
public class InvitationController {

    private final InvitationService invitationService;

    public InvitationController(InvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @PostMapping("/requests/{requestId}/invitations")
    @Operation(summary = "向需求发起邀约")
    public ApiResponse<InvitationResponse> create(@PathVariable("requestId") Long requestId,
                                                  @Valid @RequestBody CreateInvitationRequest request) {
        return ApiResponse.ok(invitationService.create(SecurityUtils.currentUserId(), requestId, request));
    }

    @GetMapping("/invitations/received")
    @Operation(summary = "我收到的邀约")
    public ApiResponse<PageResult<InvitationResponse>> received(
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(invitationService.received(SecurityUtils.currentUserId(), status, page, size));
    }

    @GetMapping("/invitations/sent")
    @Operation(summary = "我发出的邀约")
    public ApiResponse<PageResult<InvitationResponse>> sent(
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return ApiResponse.ok(invitationService.sent(SecurityUtils.currentUserId(), status, page, size));
    }

    @PostMapping("/invitations/{id}/accept")
    @Operation(summary = "接受邀约并生成互助记录")
    public ApiResponse<HelpRecordResponse> accept(@PathVariable("id") Long id) {
        return ApiResponse.ok(invitationService.accept(SecurityUtils.currentUserId(), id));
    }

    @PostMapping("/invitations/{id}/reject")
    @Operation(summary = "拒绝邀约")
    public ApiResponse<InvitationResponse> reject(@PathVariable("id") Long id,
                                                  @Valid @RequestBody(required = false) RejectInvitationRequest request) {
        String reason = request == null ? null : request.getReason();
        return ApiResponse.ok(invitationService.reject(SecurityUtils.currentUserId(), id, reason));
    }

    @PostMapping("/invitations/{id}/withdraw")
    @Operation(summary = "撤回自己发出的邀约")
    public ApiResponse<InvitationResponse> withdraw(@PathVariable("id") Long id) {
        return ApiResponse.ok(invitationService.withdraw(SecurityUtils.currentUserId(), id));
    }
}
