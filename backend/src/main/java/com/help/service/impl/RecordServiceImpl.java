package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.CacheKeys;
import com.help.common.ErrorCode;
import com.help.common.PageQuery;
import com.help.common.PageResult;
import com.help.common.StateMachines;
import com.help.common.enums.InvitationStatus;
import com.help.common.enums.RecordStatus;
import com.help.common.enums.RequestStatus;
import com.help.dto.record.HelpRecordResponse;
import com.help.entity.HelpRecord;
import com.help.entity.HelpRequest;
import com.help.entity.Invitation;
import com.help.mapper.HelpRecordMapper;
import com.help.mapper.HelpRequestMapper;
import com.help.mapper.InvitationMapper;
import com.help.mapper.ReviewMapper;
import com.help.service.CacheService;
import com.help.service.RecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RecordServiceImpl implements RecordService {

    private final HelpRecordMapper recordMapper;
    private final ReviewMapper reviewMapper;
    private final InvitationMapper invitationMapper;
    private final HelpRequestMapper requestMapper;
    private final CacheService cacheService;

    public RecordServiceImpl(HelpRecordMapper recordMapper,
                             ReviewMapper reviewMapper,
                             InvitationMapper invitationMapper,
                             HelpRequestMapper requestMapper,
                             CacheService cacheService) {
        this.recordMapper = recordMapper;
        this.reviewMapper = reviewMapper;
        this.invitationMapper = invitationMapper;
        this.requestMapper = requestMapper;
        this.cacheService = cacheService;
    }

    @Override
    public PageResult<HelpRecordResponse> listMine(Long userId, String status, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<HelpRecord> rows = recordMapper.listByUser(userId, status,
                pageQuery.getOffset(), pageQuery.getSize());
        long total = recordMapper.countByUser(userId, status);
        return PageResult.of(rows.stream().map(row -> toResponse(row, userId)).toList(),
                total, pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    public HelpRecordResponse getDetail(Long id, Long userId) {
        HelpRecord record = requireRecord(id);
        assertParticipant(record, userId);
        return toResponse(record, userId);
    }

    @Override
    @Transactional
    public HelpRecordResponse confirm(Long id, Long userId) {
        HelpRecord record = requireRecord(id);
        assertParticipant(record, userId);

        if (RecordStatus.COMPLETED.name().equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "互助已经完成，无需重复确认");
        }

        boolean isSeeker = record.getSeekerId().equals(userId);
        boolean seekerConfirmed = Integer.valueOf(1).equals(record.getSeekerConfirmed());
        boolean helperConfirmed = Integer.valueOf(1).equals(record.getHelperConfirmed());
        if (isSeeker && seekerConfirmed) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "你已确认完成");
        }
        if (!isSeeker && helperConfirmed) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "你已确认完成");
        }

        if (isSeeker) {
            seekerConfirmed = true;
        } else {
            helperConfirmed = true;
        }
        boolean bothConfirmed = seekerConfirmed && helperConfirmed;
        RecordStatus target = bothConfirmed ? RecordStatus.COMPLETED : RecordStatus.PENDING_CONFIRM;
        StateMachines.checkRecord(RecordStatus.valueOf(record.getStatus()), target);

        LocalDateTime finishedAt = bothConfirmed ? LocalDateTime.now() : null;
        recordMapper.updateConfirmation(id, seekerConfirmed, helperConfirmed, target.name(), finishedAt);

        if (bothConfirmed) {
            HelpRequest helpRequest = requestMapper.findById(record.getRequestId());
            if (helpRequest == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "关联需求不存在");
            }
            StateMachines.checkRequest(RequestStatus.valueOf(helpRequest.getStatus()),
                    RequestStatus.COMPLETED);
            requestMapper.updateStatus(record.getRequestId(), RequestStatus.COMPLETED.name());

            Invitation invitation = invitationMapper.findById(record.getInvitationId());
            if (invitation == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "关联邀约不存在");
            }
            StateMachines.checkInvitation(InvitationStatus.valueOf(invitation.getStatus()),
                    InvitationStatus.COMPLETED);
            invitationMapper.updateStatus(record.getInvitationId(), InvitationStatus.COMPLETED.name(), null);
            cacheService.delete(CacheKeys.requestDetail(record.getRequestId()));
        }

        return toResponse(recordMapper.findById(id), userId);
    }

    @Override
    public HelpRecordResponse toResponse(HelpRecord record, Long viewerId) {
        boolean reviewed = viewerId != null
                && reviewMapper.countByRecordAndFrom(record.getId(), viewerId) > 0;
        boolean completed = RecordStatus.COMPLETED.name().equals(record.getStatus());
        String myRole = null;
        if (viewerId != null) {
            if (viewerId.equals(record.getSeekerId())) {
                myRole = "SEEKER";
            } else if (viewerId.equals(record.getHelperId())) {
                myRole = "HELPER";
            }
        }
        return HelpRecordResponse.builder()
                .id(record.getId())
                .requestId(record.getRequestId())
                .requestTitle(record.getRequestTitle())
                .invitationId(record.getInvitationId())
                .seekerId(record.getSeekerId())
                .seekerNickname(record.getSeekerNickname())
                .helperId(record.getHelperId())
                .helperNickname(record.getHelperNickname())
                .status(record.getStatus())
                .seekerConfirmed(Integer.valueOf(1).equals(record.getSeekerConfirmed()))
                .helperConfirmed(Integer.valueOf(1).equals(record.getHelperConfirmed()))
                .myRole(myRole)
                .canReview(completed && myRole != null && !reviewed)
                .reviewed(reviewed)
                .finishedAt(record.getFinishedAt())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }

    private HelpRecord requireRecord(Long id) {
        HelpRecord record = recordMapper.findById(id);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "互助记录不存在");
        }
        return record;
    }

    private void assertParticipant(HelpRecord record, Long userId) {
        if (!record.getSeekerId().equals(userId) && !record.getHelperId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有互助双方可以查看或操作该记录");
        }
    }
}
