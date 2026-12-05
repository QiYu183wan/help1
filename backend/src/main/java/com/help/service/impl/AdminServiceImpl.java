package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.CacheKeys;
import com.help.common.ErrorCode;
import com.help.common.PageQuery;
import com.help.common.PageResult;
import com.help.dto.admin.AdminUserResponse;
import com.help.dto.admin.SkillCategoryFormRequest;
import com.help.dto.admin.StatsResponse;
import com.help.dto.request.RequestSummaryResponse;
import com.help.dto.skill.SkillCategoryResponse;
import com.help.entity.Region;
import com.help.entity.SkillCategory;
import com.help.entity.User;
import com.help.mapper.HelpRecordMapper;
import com.help.mapper.HelpRequestMapper;
import com.help.mapper.RegionMapper;
import com.help.mapper.ReportMapper;
import com.help.mapper.ReviewMapper;
import com.help.mapper.SkillCategoryMapper;
import com.help.mapper.UserMapper;
import com.help.service.AdminService;
import com.help.service.CacheService;
import com.help.service.RequestService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Duration STATS_TTL = Duration.ofMinutes(1);

    private final UserMapper userMapper;
    private final RegionMapper regionMapper;
    private final SkillCategoryMapper skillCategoryMapper;
    private final HelpRequestMapper requestMapper;
    private final HelpRecordMapper recordMapper;
    private final ReviewMapper reviewMapper;
    private final ReportMapper reportMapper;
    private final RequestService requestService;
    private final CacheService cacheService;

    public AdminServiceImpl(UserMapper userMapper,
                            RegionMapper regionMapper,
                            SkillCategoryMapper skillCategoryMapper,
                            HelpRequestMapper requestMapper,
                            HelpRecordMapper recordMapper,
                            ReviewMapper reviewMapper,
                            ReportMapper reportMapper,
                            RequestService requestService,
                            CacheService cacheService) {
        this.userMapper = userMapper;
        this.regionMapper = regionMapper;
        this.skillCategoryMapper = skillCategoryMapper;
        this.requestMapper = requestMapper;
        this.recordMapper = recordMapper;
        this.reviewMapper = reviewMapper;
        this.reportMapper = reportMapper;
        this.requestService = requestService;
        this.cacheService = cacheService;
    }

    @Override
    public PageResult<AdminUserResponse> users(String keyword, String status, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<User> rows = userMapper.search(trim(keyword), status,
                pageQuery.getOffset(), pageQuery.getSize());
        long total = userMapper.countSearch(trim(keyword), status);
        Map<Long, String> regionNames = regionMapper.findAll().stream()
                .collect(Collectors.toMap(Region::getId, Region::getName));
        List<AdminUserResponse> list = rows.stream()
                .map(user -> toAdminUser(user, regionNames))
                .toList();
        return PageResult.of(list, total, pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    @Transactional
    public AdminUserResponse updateUserStatus(Long adminId, Long userId, String status) {
        if (adminId.equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能修改自己的账号状态");
        }
        User user = userMapper.findById(userId);
        if (user == null || "DELETED".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (userMapper.findRoleCodesByUserId(userId).contains("ADMIN")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能修改管理员账号状态");
        }
        userMapper.updateStatus(userId, status);
        Map<Long, String> regionNames = regionMapper.findAll().stream()
                .collect(Collectors.toMap(Region::getId, Region::getName));
        return toAdminUser(userMapper.findById(userId), regionNames);
    }

    @Override
    public PageResult<RequestSummaryResponse> requests(String keyword, String requestType, Long categoryId,
                                                        Long regionId, String serviceMode, String status,
                                                        Integer page, Integer size) {
        return requestService.adminSearch(keyword, requestType, categoryId, regionId,
                serviceMode, status, page, size);
    }

    @Override
    public StatsResponse stats() {
        Optional<StatsResponse> cached = cacheService.get(CacheKeys.STATS, StatsResponse.class);
        if (cached.isPresent()) {
            return cached.get();
        }

        Double avg = reviewMapper.avgRatingAll();
        double averageRating = avg == null ? 0.0 : Math.round(avg * 10) / 10.0;
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (String status : List.of("PENDING_MATCH", "INVITING", "IN_PROGRESS",
                "COMPLETED", "CANCELLED", "HIDDEN")) {
            statusCounts.put(status, 0L);
        }
        statusCounts.putAll(countMap(requestMapper.countGroupByStatus()));
        Map<String, Long> typeCounts = new LinkedHashMap<>();
        typeCounts.put("SEEK_HELP", 0L);
        typeCounts.put("OFFER_HELP", 0L);
        typeCounts.putAll(countMap(requestMapper.countGroupByType()));

        StatsResponse stats = StatsResponse.builder()
                .userCount(userMapper.countAll())
                .activeUserCount(userMapper.countActive())
                .requestCount(requestMapper.countAll())
                .completedRequestCount(requestMapper.countByStatus("COMPLETED"))
                .recordCount(recordMapper.countAll())
                .reviewCount(reviewMapper.countAll())
                .pendingReportCount(reportMapper.countPending())
                .averageRating(averageRating)
                .requestStatusCounts(statusCounts)
                .requestTypeCounts(typeCounts)
                .build();
        cacheService.set(CacheKeys.STATS, stats, STATS_TTL);
        return stats;
    }

    @Override
    public List<SkillCategoryResponse> listCategories() {
        return skillCategoryMapper.findAll().stream().map(this::toCategoryResponse).toList();
    }

    @Override
    @Transactional
    public SkillCategoryResponse createCategory(SkillCategoryFormRequest request) {
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();
        if (skillCategoryMapper.countByCodeExcludingId(code, -1L) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "分类编码已存在");
        }
        if (skillCategoryMapper.countByNameExcludingId(name, -1L) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "分类名称已存在");
        }
        SkillCategory category = new SkillCategory();
        category.setCode(code);
        category.setName(name);
        category.setDescription(trim(request.getDescription()));
        category.setStatus(request.getStatus() == null ? "ENABLED" : request.getStatus());
        category.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        skillCategoryMapper.insert(category);
        cacheService.delete(CacheKeys.CATEGORIES);
        return toCategoryResponse(skillCategoryMapper.findById(category.getId()));
    }

    @Override
    @Transactional
    public SkillCategoryResponse updateCategory(Long id, SkillCategoryFormRequest request) {
        SkillCategory category = skillCategoryMapper.findById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "技能分类不存在");
        }
        String code = request.getCode().trim().toUpperCase();
        if (!code.equals(category.getCode())) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "分类编码不可修改");
        }
        String name = request.getName().trim();
        if (skillCategoryMapper.countByNameExcludingId(name, id) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "分类名称已存在");
        }
        category.setName(name);
        category.setDescription(trim(request.getDescription()));
        category.setStatus(request.getStatus() == null ? category.getStatus() : request.getStatus());
        category.setSortOrder(request.getSortOrder() == null ? category.getSortOrder() : request.getSortOrder());
        skillCategoryMapper.update(category);
        cacheService.delete(CacheKeys.CATEGORIES);
        return toCategoryResponse(skillCategoryMapper.findById(id));
    }

    private AdminUserResponse toAdminUser(User user, Map<Long, String> regionNames) {
        return AdminUserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .regionId(user.getRegionId())
                .regionName(user.getRegionId() == null ? null : regionNames.get(user.getRegionId()))
                .serviceModePref(user.getServiceModePref())
                .status(user.getStatus())
                .roles(userMapper.findRoleCodesByUserId(user.getId()))
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private SkillCategoryResponse toCategoryResponse(SkillCategory category) {
        return SkillCategoryResponse.builder()
                .id(category.getId())
                .code(category.getCode())
                .name(category.getName())
                .description(category.getDescription())
                .status(category.getStatus())
                .sortOrder(category.getSortOrder())
                .build();
    }

    private Map<String, Long> countMap(List<Map<String, Object>> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Object key = row.get("k");
            Object value = row.get("v");
            if (key != null) {
                result.put(String.valueOf(key), value instanceof Number number ? number.longValue() : 0L);
            }
        }
        return result;
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
