package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.ErrorCode;
import com.help.common.PageQuery;
import com.help.common.PageResult;
import com.help.common.enums.ReportStatus;
import com.help.common.enums.TargetType;
import com.help.dto.report.CreateReportRequest;
import com.help.dto.report.HandleReportRequest;
import com.help.dto.report.ReportResponse;
import com.help.entity.HelpRequest;
import com.help.entity.Report;
import com.help.entity.User;
import com.help.mapper.HelpRequestMapper;
import com.help.mapper.ReportMapper;
import com.help.mapper.UserMapper;
import com.help.service.ReportService;
import com.help.service.RequestService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReportServiceImpl implements ReportService {

    private final ReportMapper reportMapper;
    private final HelpRequestMapper requestMapper;
    private final UserMapper userMapper;
    private final RequestService requestService;

    public ReportServiceImpl(ReportMapper reportMapper,
                             HelpRequestMapper requestMapper,
                             UserMapper userMapper,
                             RequestService requestService) {
        this.reportMapper = reportMapper;
        this.requestMapper = requestMapper;
        this.userMapper = userMapper;
        this.requestService = requestService;
    }

    @Override
    @Transactional
    public ReportResponse create(Long userId, CreateReportRequest request) {
        if (TargetType.REQUEST.name().equals(request.getTargetType())) {
            HelpRequest helpRequest = requestMapper.findById(request.getTargetId());
            if (helpRequest == null || Integer.valueOf(1).equals(helpRequest.getDeleted())) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "举报的需求不存在");
            }
            if (helpRequest.getUserId().equals(userId)) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "不能举报自己发布的需求");
            }
        } else {
            User target = userMapper.findById(request.getTargetId());
            if (target == null || "DELETED".equals(target.getStatus())) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "举报的用户不存在");
            }
            if (target.getId().equals(userId)) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "不能举报自己");
            }
        }
        if (reportMapper.countPendingByReporterAndTarget(userId, request.getTargetType(),
                request.getTargetId()) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "你已提交过待处理的举报");
        }

        Report report = new Report();
        report.setReporterId(userId);
        report.setTargetType(request.getTargetType());
        report.setTargetId(request.getTargetId());
        report.setReason(request.getReason().trim());
        report.setDescription(request.getDescription() == null ? null : request.getDescription().trim());
        report.setStatus(ReportStatus.PENDING.name());
        reportMapper.insert(report);
        return toResponse(reportMapper.findById(report.getId()));
    }

    @Override
    public PageResult<ReportResponse> listMine(Long userId, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<Report> rows = reportMapper.listByReporter(userId,
                pageQuery.getOffset(), pageQuery.getSize());
        long total = reportMapper.countByReporter(userId);
        return PageResult.of(rows.stream().map(this::toResponse).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    public PageResult<ReportResponse> adminList(String status, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<Report> rows = reportMapper.adminSearch(status,
                pageQuery.getOffset(), pageQuery.getSize());
        long total = reportMapper.adminCount(status);
        return PageResult.of(rows.stream().map(this::toResponse).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    @Transactional
    public ReportResponse handle(Long adminId, Long reportId, HandleReportRequest request) {
        Report report = reportMapper.findById(reportId);
        if (report == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "举报不存在");
        }
        if (!ReportStatus.PENDING.name().equals(report.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "该举报已处理");
        }

        if (ReportStatus.PROCESSED.name().equals(request.getStatus())) {
            if (TargetType.REQUEST.name().equals(report.getTargetType())
                    && Boolean.TRUE.equals(request.getHideTarget())) {
                HelpRequest target = requestMapper.findById(report.getTargetId());
                if (target != null && !"HIDDEN".equals(target.getStatus())) {
                    requestService.hide(target.getId());
                }
            }
            if (TargetType.USER.name().equals(report.getTargetType())
                    && Boolean.TRUE.equals(request.getDisableTarget())) {
                disableReportedUser(adminId, report.getTargetId());
            }
        }

        reportMapper.updateHandle(reportId, request.getStatus(), adminId,
                request.getHandleResult().trim(), LocalDateTime.now());
        return toResponse(reportMapper.findById(reportId));
    }

    private void disableReportedUser(Long adminId, Long targetUserId) {
        if (adminId.equals(targetUserId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能禁用自己");
        }
        User target = userMapper.findById(targetUserId);
        if (target == null || "DELETED".equals(target.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "举报的用户不存在");
        }
        if (userMapper.findRoleCodesByUserId(targetUserId).contains("ADMIN")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能禁用管理员账号");
        }
        if (!"DISABLED".equals(target.getStatus())) {
            userMapper.updateStatus(targetUserId, "DISABLED");
        }
    }

    private ReportResponse toResponse(Report report) {
        return ReportResponse.builder()
                .id(report.getId())
                .reporterId(report.getReporterId())
                .reporterNickname(report.getReporterNickname())
                .targetType(report.getTargetType())
                .targetId(report.getTargetId())
                .targetTitle(report.getTargetTitle())
                .reason(report.getReason())
                .description(report.getDescription())
                .status(report.getStatus())
                .handlerId(report.getHandlerId())
                .handlerNickname(report.getHandlerNickname())
                .handleResult(report.getHandleResult())
                .handledAt(report.getHandledAt())
                .createdAt(report.getCreatedAt())
                .build();
    }
}
