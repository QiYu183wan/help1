package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.CacheKeys;
import com.help.common.ErrorCode;
import com.help.common.PageQuery;
import com.help.common.PageResult;
import com.help.common.StateMachines;
import com.help.common.enums.InvitationStatus;
import com.help.common.enums.RequestStatus;
import com.help.common.enums.RequestType;
import com.help.dto.invitation.CreateInvitationRequest;
import com.help.dto.invitation.InvitationResponse;
import com.help.dto.record.HelpRecordResponse;
import com.help.entity.HelpRecord;
import com.help.entity.HelpRequest;
import com.help.entity.Invitation;
import com.help.mapper.HelpRecordMapper;
import com.help.mapper.HelpRequestMapper;
import com.help.mapper.InvitationMapper;
import com.help.mapper.UserMapper;
import com.help.service.CacheService;
import com.help.service.InvitationService;
import com.help.service.RecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InvitationServiceImpl implements InvitationService {

    private final InvitationMapper invitationMapper;
    private final HelpRequestMapper requestMapper;
    private final HelpRecordMapper recordMapper;
    private final UserMapper userMapper;
    private final RecordService recordService;
    private final CacheService cacheService;

    public InvitationServiceImpl(InvitationMapper invitationMapper,
                                 HelpRequestMapper requestMapper,
                                 HelpRecordMapper recordMapper,
                                 UserMapper userMapper,
                                 RecordService recordService,
                                 CacheService cacheService) {
        this.invitationMapper = invitationMapper;
        this.requestMapper = requestMapper;
        this.recordMapper = recordMapper;
        this.userMapper = userMapper;
        this.recordService = recordService;
        this.cacheService = cacheService;
    }

    @Override
    @Transactional
    public InvitationResponse create(Long userId, Long requestId, CreateInvitationRequest request) {
        HelpRequest helpRequest = requestMapper.findById(requestId);
        if (helpRequest == null || Integer.valueOf(1).equals(helpRequest.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求不存在");
        }
        if (!RequestStatus.PENDING_MATCH.name().equals(helpRequest.getStatus())
                && !RequestStatus.INVITING.name().equals(helpRequest.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "当前需求不可邀约");
        }
        if (helpRequest.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "不能向自己发布的需求发起邀约");
        }
        if (userMapper.findRoleCodesByUserId(userId).contains("ADMIN")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "管理员账号不参与互助业务");
        }
        if (invitationMapper.countPendingByRequestAndInviter(requestId, userId) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "你已向该需求发起过待处理的邀约");
        }

        Invitation invitation = new Invitation();
        invitation.setRequestId(requestId);
        invitation.setInviterId(userId);
        invitation.setInviteeId(helpRequest.getUserId());
        invitation.setMessage(request.getMessage() == null ? null : request.getMessage().trim());
        invitation.setProposedTime(request.getProposedTime());
        invitation.setStatus(InvitationStatus.PENDING.name());
        invitationMapper.insert(invitation);

        if (RequestStatus.PENDING_MATCH.name().equals(helpRequest.getStatus())) {
            StateMachines.checkRequest(RequestStatus.PENDING_MATCH, RequestStatus.INVITING);
            requestMapper.updateStatus(requestId, RequestStatus.INVITING.name());
        }
        cacheService.delete(CacheKeys.requestDetail(requestId));
        return toResponse(invitationMapper.findById(invitation.getId()));
    }

    @Override
    @Transactional
    public HelpRecordResponse accept(Long userId, Long invitationId) {
        Invitation invitation = requireInvitation(invitationId);
        if (!invitation.getInviteeId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有需求发布者可以接受邀约");
        }
        if (!InvitationStatus.PENDING.name().equals(invitation.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "该邀约当前不可接受");
        }
        HelpRequest helpRequest = requestMapper.findById(invitation.getRequestId());
        if (helpRequest == null || !RequestStatus.INVITING.name().equals(helpRequest.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "需求当前状态不允许接受邀约");
        }

        StateMachines.checkInvitation(InvitationStatus.PENDING, InvitationStatus.ACCEPTED);
        invitationMapper.updateStatus(invitationId, InvitationStatus.ACCEPTED.name(), null);
        invitationMapper.rejectPendingByRequest(helpRequest.getId(), invitationId,
                "需求已与其他邻居达成互助意向");

        StateMachines.checkRequest(RequestStatus.INVITING, RequestStatus.IN_PROGRESS);
        requestMapper.updateStatus(helpRequest.getId(), RequestStatus.IN_PROGRESS.name());

        HelpRecord record = new HelpRecord();
        record.setRequestId(helpRequest.getId());
        record.setInvitationId(invitationId);
        if (RequestType.SEEK_HELP.name().equals(helpRequest.getRequestType())) {
            record.setSeekerId(helpRequest.getUserId());
            record.setHelperId(invitation.getInviterId());
        } else {
            record.setSeekerId(invitation.getInviterId());
            record.setHelperId(helpRequest.getUserId());
        }
        record.setStatus("IN_PROGRESS");
        recordMapper.insert(record);

        cacheService.delete(CacheKeys.requestDetail(helpRequest.getId()));
        return recordService.toResponse(recordMapper.findById(record.getId()), userId);
    }

    @Override
    @Transactional
    public InvitationResponse reject(Long userId, Long invitationId, String reason) {
        Invitation invitation = requireInvitation(invitationId);
        if (!invitation.getInviteeId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有需求发布者可以拒绝邀约");
        }
        if (!InvitationStatus.PENDING.name().equals(invitation.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "该邀约当前不可拒绝");
        }
        StateMachines.checkInvitation(InvitationStatus.PENDING, InvitationStatus.REJECTED);
        invitationMapper.updateStatus(invitationId, InvitationStatus.REJECTED.name(),
                reason == null || reason.isBlank() ? "对方拒绝了邀约" : reason.trim());
        refreshRequestStatus(invitation.getRequestId());
        return toResponse(invitationMapper.findById(invitationId));
    }

    @Override
    @Transactional
    public InvitationResponse withdraw(Long userId, Long invitationId) {
        Invitation invitation = requireInvitation(invitationId);
        if (!invitation.getInviterId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有邀约发起者可以撤回");
        }
        if (!InvitationStatus.PENDING.name().equals(invitation.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "该邀约当前不可撤回");
        }
        StateMachines.checkInvitation(InvitationStatus.PENDING, InvitationStatus.WITHDRAWN);
        invitationMapper.updateStatus(invitationId, InvitationStatus.WITHDRAWN.name(), null);
        refreshRequestStatus(invitation.getRequestId());
        return toResponse(invitationMapper.findById(invitationId));
    }

    @Override
    public PageResult<InvitationResponse> received(Long userId, String status, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<Invitation> rows = invitationMapper.listReceived(userId, status,
                pageQuery.getOffset(), pageQuery.getSize());
        long total = invitationMapper.countReceived(userId, status);
        return PageResult.of(rows.stream().map(this::toResponse).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    public PageResult<InvitationResponse> sent(Long userId, String status, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<Invitation> rows = invitationMapper.listSent(userId, status,
                pageQuery.getOffset(), pageQuery.getSize());
        long total = invitationMapper.countSent(userId, status);
        return PageResult.of(rows.stream().map(this::toResponse).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    private Invitation requireInvitation(Long id) {
        Invitation invitation = invitationMapper.findById(id);
        if (invitation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "邀约不存在");
        }
        return invitation;
    }

    /**
     * 当需求处于邀约中且已无待处理邀约时，回到待匹配状态。
     */
    private void refreshRequestStatus(Long requestId) {
        HelpRequest helpRequest = requestMapper.findById(requestId);
        if (helpRequest != null
                && RequestStatus.INVITING.name().equals(helpRequest.getStatus())
                && invitationMapper.countPendingByRequest(requestId) == 0) {
            StateMachines.checkRequest(RequestStatus.INVITING, RequestStatus.PENDING_MATCH);
            requestMapper.updateStatus(requestId, RequestStatus.PENDING_MATCH.name());
        }
        cacheService.delete(CacheKeys.requestDetail(requestId));
    }

    private InvitationResponse toResponse(Invitation invitation) {
        return InvitationResponse.builder()
                .id(invitation.getId())
                .requestId(invitation.getRequestId())
                .requestTitle(invitation.getRequestTitle())
                .requestType(invitation.getRequestType())
                .inviterId(invitation.getInviterId())
                .inviterNickname(invitation.getInviterNickname())
                .inviterAvatarUrl(invitation.getInviterAvatarUrl())
                .inviteeId(invitation.getInviteeId())
                .inviteeNickname(invitation.getInviteeNickname())
                .message(invitation.getMessage())
                .proposedTime(invitation.getProposedTime())
                .status(invitation.getStatus())
                .rejectReason(invitation.getRejectReason())
                .createdAt(invitation.getCreatedAt())
                .updatedAt(invitation.getUpdatedAt())
                .build();
    }
}
