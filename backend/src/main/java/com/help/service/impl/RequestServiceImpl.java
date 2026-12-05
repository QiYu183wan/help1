package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.CacheKeys;
import com.help.common.ErrorCode;
import com.help.common.PageQuery;
import com.help.common.PageResult;
import com.help.common.StateMachines;
import com.help.common.Tags;
import com.help.common.enums.RequestStatus;
import com.help.dto.request.RequestDetailResponse;
import com.help.dto.request.RequestFormRequest;
import com.help.dto.request.RequestSummaryResponse;
import com.help.entity.HelpRequest;
import com.help.entity.Region;
import com.help.entity.SkillCategory;
import com.help.mapper.HelpRequestMapper;
import com.help.mapper.InvitationMapper;
import com.help.mapper.RegionMapper;
import com.help.mapper.SkillCategoryMapper;
import com.help.service.CacheService;
import com.help.service.RequestService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class RequestServiceImpl implements RequestService {

    private static final Set<String> VISIBLE_STATUSES =
            Set.of("PENDING_MATCH", "INVITING", "IN_PROGRESS", "COMPLETED");
    private static final Duration DETAIL_TTL = Duration.ofMinutes(5);

    private final HelpRequestMapper requestMapper;
    private final SkillCategoryMapper skillCategoryMapper;
    private final RegionMapper regionMapper;
    private final InvitationMapper invitationMapper;
    private final CacheService cacheService;

    public RequestServiceImpl(HelpRequestMapper requestMapper,
                              SkillCategoryMapper skillCategoryMapper,
                              RegionMapper regionMapper,
                              InvitationMapper invitationMapper,
                              CacheService cacheService) {
        this.requestMapper = requestMapper;
        this.skillCategoryMapper = skillCategoryMapper;
        this.regionMapper = regionMapper;
        this.invitationMapper = invitationMapper;
        this.cacheService = cacheService;
    }

    @Override
    public PageResult<RequestSummaryResponse> search(String keyword, String requestType, Long categoryId,
                                                     Long regionId, String serviceMode, String status,
                                                     String sort, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        String order = "hot".equals(sort) ? "hot" : "latest";
        List<HelpRequest> rows = requestMapper.search(trim(keyword), requestType, categoryId, regionId,
                serviceMode, status, null, true, order, pageQuery.getOffset(), pageQuery.getSize());
        long total = requestMapper.countSearch(trim(keyword), requestType, categoryId, regionId,
                serviceMode, status, null, true);
        return PageResult.of(rows.stream().map(this::toSummary).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    public PageResult<RequestSummaryResponse> myRequests(Long userId, String status, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<HelpRequest> rows = requestMapper.search(null, null, null, null, null, status,
                userId, false, "latest", pageQuery.getOffset(), pageQuery.getSize());
        long total = requestMapper.countSearch(null, null, null, null, null, status, userId, false);
        return PageResult.of(rows.stream().map(this::toSummary).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    public PageResult<RequestSummaryResponse> adminSearch(String keyword, String requestType, Long categoryId,
                                                          Long regionId, String serviceMode, String status,
                                                          Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<HelpRequest> rows = requestMapper.search(trim(keyword), requestType, categoryId, regionId,
                serviceMode, status, null, false, "latest", pageQuery.getOffset(), pageQuery.getSize());
        long total = requestMapper.countSearch(trim(keyword), requestType, categoryId, regionId,
                serviceMode, status, null, false);
        return PageResult.of(rows.stream().map(this::toSummary).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    public RequestDetailResponse getDetail(Long id, Long viewerId, boolean admin) {
        String cacheKey = CacheKeys.requestDetail(id);
        Optional<RequestDetailResponse> cached = cacheService.get(cacheKey, RequestDetailResponse.class);
        if (cached.isPresent()) {
            HelpRequest access = requestMapper.findStatusById(id);
            boolean canView = access != null
                    && !Integer.valueOf(1).equals(access.getDeleted())
                    && (VISIBLE_STATUSES.contains(access.getStatus())
                    || (viewerId != null && (viewerId.equals(access.getUserId()) || admin)));
            if (!canView) {
                cacheService.delete(cacheKey);
                throw new BusinessException(ErrorCode.NOT_FOUND, "需求不存在");
            }
            requestMapper.incrementViewCount(id);
            RequestDetailResponse dto = cached.get();
            dto.setViewCount((dto.getViewCount() == null ? 0 : dto.getViewCount()) + 1);
            return dto;
        }

        HelpRequest request = requestMapper.findById(id);
        if (request == null || Integer.valueOf(1).equals(request.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求不存在");
        }
        boolean privileged = viewerId != null
                && (viewerId.equals(request.getUserId()) || admin);
        if (!VISIBLE_STATUSES.contains(request.getStatus()) && !privileged) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求不存在");
        }

        requestMapper.incrementViewCount(id);
        RequestDetailResponse detail = toDetail(request);
        detail.setViewCount((request.getViewCount() == null ? 0 : request.getViewCount()) + 1);
        if (VISIBLE_STATUSES.contains(request.getStatus())) {
            cacheService.set(cacheKey, detail, DETAIL_TTL);
        }
        return detail;
    }

    @Override
    @Transactional
    public RequestDetailResponse create(Long userId, RequestFormRequest request) {
        HelpRequest entity = new HelpRequest();
        entity.setUserId(userId);
        applyForm(entity, request);
        entity.setStatus(RequestStatus.PENDING_MATCH.name());
        entity.setViewCount(0);
        entity.setDeleted(0);
        requestMapper.insert(entity);
        return toDetail(requestMapper.findById(entity.getId()));
    }

    @Override
    @Transactional
    public RequestDetailResponse update(Long userId, Long id, RequestFormRequest request) {
        HelpRequest entity = requireRequest(id);
        ensureOwner(entity, userId);
        if (!RequestStatus.PENDING_MATCH.name().equals(entity.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "只有待匹配状态的需求可以编辑");
        }
        applyForm(entity, request);
        requestMapper.update(entity);
        cacheService.delete(CacheKeys.requestDetail(id));
        return toDetail(requestMapper.findById(id));
    }

    @Override
    @Transactional
    public void cancel(Long userId, Long id) {
        HelpRequest entity = requireRequest(id);
        ensureOwner(entity, userId);
        StateMachines.checkRequest(RequestStatus.valueOf(entity.getStatus()), RequestStatus.CANCELLED);
        requestMapper.updateStatus(id, RequestStatus.CANCELLED.name());
        invitationMapper.rejectPendingByRequest(id, null, "需求已取消");
        cacheService.delete(CacheKeys.requestDetail(id));
    }

    @Override
    @Transactional
    public void hide(Long id) {
        HelpRequest entity = requireRequest(id);
        StateMachines.checkRequest(RequestStatus.valueOf(entity.getStatus()), RequestStatus.HIDDEN);
        requestMapper.updateStatus(id, RequestStatus.HIDDEN.name());
        invitationMapper.rejectPendingByRequest(id, null, "需求已被管理员隐藏");
        cacheService.delete(CacheKeys.requestDetail(id));
    }

    @Override
    @Transactional
    public void restore(Long id) {
        HelpRequest entity = requireRequest(id);
        StateMachines.checkRequest(RequestStatus.valueOf(entity.getStatus()), RequestStatus.PENDING_MATCH);
        requestMapper.updateStatus(id, RequestStatus.PENDING_MATCH.name());
        cacheService.delete(CacheKeys.requestDetail(id));
    }

    @Override
    public RequestSummaryResponse toSummary(HelpRequest request) {
        return RequestSummaryResponse.builder()
                .id(request.getId())
                .title(request.getTitle())
                .requestType(request.getRequestType())
                .categoryId(request.getCategoryId())
                .categoryName(request.getCategoryName())
                .tags(Tags.split(request.getTags()))
                .durationMinutes(request.getDurationMinutes())
                .serviceMode(request.getServiceMode())
                .regionId(request.getRegionId())
                .regionName(request.getRegionName())
                .status(request.getStatus())
                .ownerId(request.getUserId())
                .ownerNickname(request.getOwnerNickname())
                .ownerAvatarUrl(request.getOwnerAvatarUrl())
                .viewCount(request.getViewCount())
                .createdAt(request.getCreatedAt())
                .build();
    }

    private RequestDetailResponse toDetail(HelpRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求不存在");
        }
        return RequestDetailResponse.builder()
                .id(request.getId())
                .ownerId(request.getUserId())
                .ownerNickname(request.getOwnerNickname())
                .ownerAvatarUrl(request.getOwnerAvatarUrl())
                .title(request.getTitle())
                .description(request.getDescription())
                .requestType(request.getRequestType())
                .categoryId(request.getCategoryId())
                .categoryName(request.getCategoryName())
                .tags(Tags.split(request.getTags()))
                .durationMinutes(request.getDurationMinutes())
                .serviceMode(request.getServiceMode())
                .regionId(request.getRegionId())
                .regionName(request.getRegionName())
                .availableTimeDesc(request.getAvailableTimeDesc())
                .availableWeekday(request.getAvailableWeekday())
                .availableStartTime(request.getAvailableStartTime())
                .availableEndTime(request.getAvailableEndTime())
                .status(request.getStatus())
                .viewCount(request.getViewCount())
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .build();
    }

    private void applyForm(HelpRequest entity, RequestFormRequest form) {
        SkillCategory category = skillCategoryMapper.findById(form.getCategoryId());
        if (category == null || !"ENABLED".equals(category.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "技能分类不存在或已禁用");
        }
        Region region = regionMapper.findById(form.getRegionId());
        if (region == null) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "社区/区域不存在");
        }

        List<String> tags = Tags.normalize(form.getTags());
        if (tags.size() > 5) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "技能标签最多5个");
        }
        for (String tag : tags) {
            if (tag.length() > 20) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "单个技能标签不能超过20个字符");
            }
        }
        String joinedTags = Tags.join(tags);
        if (joinedTags != null && joinedTags.length() > 200) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "技能标签总长度不能超过200个字符");
        }

        if (form.getAvailableWeekday() != null) {
            if (form.getAvailableStartTime() == null || form.getAvailableEndTime() == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "填写星期时必须同时填写开始和结束时间");
            }
            if (!form.getAvailableStartTime().isBefore(form.getAvailableEndTime())) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "可用开始时间必须早于结束时间");
            }
        }

        entity.setTitle(form.getTitle().trim());
        entity.setDescription(form.getDescription().trim());
        entity.setRequestType(form.getRequestType());
        entity.setCategoryId(form.getCategoryId());
        entity.setTags(joinedTags);
        entity.setDurationMinutes(form.getDurationMinutes());
        entity.setServiceMode(form.getServiceMode());
        entity.setRegionId(form.getRegionId());
        entity.setAvailableTimeDesc(trim(form.getAvailableTimeDesc()));
        entity.setAvailableWeekday(form.getAvailableWeekday());
        entity.setAvailableStartTime(form.getAvailableWeekday() == null ? null : form.getAvailableStartTime());
        entity.setAvailableEndTime(form.getAvailableWeekday() == null ? null : form.getAvailableEndTime());
    }

    private HelpRequest requireRequest(Long id) {
        HelpRequest request = requestMapper.findById(id);
        if (request == null || Integer.valueOf(1).equals(request.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求不存在");
        }
        return request;
    }

    private void ensureOwner(HelpRequest request, Long userId) {
        if (!request.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己发布的需求");
        }
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
