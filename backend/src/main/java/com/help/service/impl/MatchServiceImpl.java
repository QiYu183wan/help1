package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.ErrorCode;
import com.help.common.Tags;
import com.help.config.MatchProperties;
import com.help.dto.match.MatchCandidateResponse;
import com.help.dto.match.MatchRequestResponse;
import com.help.dto.user.SkillResponse;
import com.help.entity.HelpRequest;
import com.help.entity.Region;
import com.help.entity.User;
import com.help.entity.UserAvailableSlot;
import com.help.entity.UserSkill;
import com.help.mapper.HelpRequestMapper;
import com.help.mapper.RegionMapper;
import com.help.mapper.UserAvailableSlotMapper;
import com.help.mapper.UserMapper;
import com.help.mapper.UserSkillMapper;
import com.help.service.MatchService;
import com.help.service.RequestService;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 可解释规则匹配：技能分类 40 + 标签 20 + 服务方式 15 + 时间 15 + 区域 10。
 * 分数与原因同时返回，权重可通过 help.match.weights.* 调整。
 */
@Service
public class MatchServiceImpl implements MatchService {

    private final UserMapper userMapper;
    private final UserSkillMapper userSkillMapper;
    private final UserAvailableSlotMapper slotMapper;
    private final RegionMapper regionMapper;
    private final HelpRequestMapper requestMapper;
    private final RequestService requestService;
    private final MatchProperties matchProperties;

    public MatchServiceImpl(UserMapper userMapper,
                            UserSkillMapper userSkillMapper,
                            UserAvailableSlotMapper slotMapper,
                            RegionMapper regionMapper,
                            HelpRequestMapper requestMapper,
                            RequestService requestService,
                            MatchProperties matchProperties) {
        this.userMapper = userMapper;
        this.userSkillMapper = userSkillMapper;
        this.slotMapper = slotMapper;
        this.regionMapper = regionMapper;
        this.requestMapper = requestMapper;
        this.requestService = requestService;
        this.matchProperties = matchProperties;
    }

    @Override
    public List<MatchCandidateResponse> candidates(Long requestId, Long viewerId, boolean admin) {
        HelpRequest request = requestMapper.findById(requestId);
        if (request == null || Integer.valueOf(1).equals(request.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求不存在");
        }
        if (!admin && !request.getUserId().equals(viewerId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有需求发布者可以查看匹配建议");
        }

        List<User> users = userMapper.findMatchableUsers().stream()
                .filter(user -> !user.getId().equals(request.getUserId()))
                .toList();
        if (users.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = users.stream().map(User::getId).toList();
        Map<Long, List<UserSkill>> skillsByUser = userSkillMapper.findByUserIds(userIds).stream()
                .collect(Collectors.groupingBy(UserSkill::getUserId));
        Map<Long, List<UserAvailableSlot>> slotsByUser = slotMapper.findByUserIds(userIds).stream()
                .collect(Collectors.groupingBy(UserAvailableSlot::getUserId));
        Map<Long, Region> regions = regionMap();

        List<MatchCandidateResponse> result = new ArrayList<>();
        for (User user : users) {
            List<UserSkill> skills = skillsByUser.getOrDefault(user.getId(), List.of());
            List<UserAvailableSlot> slots = slotsByUser.getOrDefault(user.getId(), List.of());
            ScoreResult score = score(user, skills, slots, request, regions);
            if (score.total <= 0 || (!score.categoryMatched && score.tagOverlap == 0)) {
                continue;
            }
            Region region = user.getRegionId() == null ? null : regions.get(user.getRegionId());
            result.add(MatchCandidateResponse.builder()
                    .userId(user.getId())
                    .nickname(user.getNickname())
                    .avatarUrl(user.getAvatarUrl())
                    .bio(user.getBio())
                    .regionId(user.getRegionId())
                    .regionName(region == null ? null : region.getName())
                    .serviceModePref(user.getServiceModePref())
                    .skills(toSkillResponses(skills))
                    .score(score.total)
                    .reasons(score.reasons)
                    .build());
        }
        return result.stream()
                .sorted(Comparator.comparingInt(MatchCandidateResponse::getScore).reversed())
                .limit(matchProperties.getMaxCandidates())
                .toList();
    }

    @Override
    public List<MatchRequestResponse> forMe(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        List<UserSkill> skills = userSkillMapper.findByUserId(userId);
        List<UserAvailableSlot> slots = slotMapper.findByUserId(userId);
        Map<Long, Region> regions = regionMap();

        List<HelpRequest> requests = requestMapper.findMatchable(userId, 200);
        List<MatchRequestResponse> result = new ArrayList<>();
        for (HelpRequest request : requests) {
            ScoreResult score = score(user, skills, slots, request, regions);
            if (score.total <= 0 || (!score.categoryMatched && score.tagOverlap == 0)) {
                continue;
            }
            result.add(MatchRequestResponse.builder()
                    .request(requestService.toSummary(request))
                    .score(score.total)
                    .reasons(score.reasons)
                    .build());
        }
        return result.stream()
                .sorted(Comparator.comparingInt(MatchRequestResponse::getScore).reversed())
                .limit(matchProperties.getMaxCandidates())
                .toList();
    }

    private ScoreResult score(User user, List<UserSkill> skills, List<UserAvailableSlot> slots,
                              HelpRequest request, Map<Long, Region> regions) {
        ScoreResult result = new ScoreResult();
        MatchProperties.Weights weights = matchProperties.getWeights();

        boolean categoryMatched = skills.stream()
                .anyMatch(skill -> skill.getCategoryId().equals(request.getCategoryId()));
        if (categoryMatched) {
            result.total += weights.getCategory();
            result.categoryMatched = true;
            result.reasons.add("技能分类匹配：" + request.getCategoryName());
        }

        List<String> requestTags = Tags.split(request.getTags());
        Map<String, String> userTags = new HashMap<>();
        for (UserSkill skill : skills) {
            userTags.putIfAbsent(skill.getTag().toLowerCase(Locale.ROOT), skill.getTag());
        }
        List<String> overlap = new ArrayList<>();
        for (String tag : requestTags) {
            String original = userTags.get(tag.toLowerCase(Locale.ROOT));
            if (original != null && !overlap.contains(original)) {
                overlap.add(original);
            }
        }
        if (!overlap.isEmpty()) {
            result.tagOverlap = overlap.size();
            int tagScore = (int) Math.ceil(overlap.size() * 1.0 * weights.getTag() / requestTags.size());
            result.total += Math.min(weights.getTag(), tagScore);
            result.reasons.add("共同技能标签：" + String.join("、", overlap));
        }

        String mode = request.getServiceMode();
        String pref = user.getServiceModePref();
        if (mode != null && mode.equals(pref)) {
            result.total += weights.getServiceMode();
            result.reasons.add("服务方式一致：" + serviceModeLabel(mode));
        } else if ("BOTH".equals(mode) || "BOTH".equals(pref)) {
            result.total += Math.max(1, weights.getServiceMode() * 2 / 3);
            result.reasons.add("服务方式可协商（一方接受线上或线下）");
        }

        if (request.getAvailableWeekday() != null
                && request.getAvailableStartTime() != null
                && request.getAvailableEndTime() != null) {
            int maxOverlap = 0;
            for (UserAvailableSlot slot : slots) {
                if (!request.getAvailableWeekday().equals(slot.getWeekday())) {
                    continue;
                }
                int minutes = overlapMinutes(slot.getStartTime(), slot.getEndTime(),
                        request.getAvailableStartTime(), request.getAvailableEndTime());
                maxOverlap = Math.max(maxOverlap, minutes);
            }
            if (maxOverlap > 0) {
                int duration = request.getDurationMinutes() == null ? 60 : request.getDurationMinutes();
                int timeScore = (int) Math.round(maxOverlap * 1.0 * weights.getTime() / duration);
                result.total += Math.min(weights.getTime(), timeScore);
                result.reasons.add("可用时间重合 " + maxOverlap + " 分钟");
            }
        }

        if (request.getRegionId() != null && request.getRegionId().equals(user.getRegionId())) {
            Region region = regions.get(user.getRegionId());
            result.total += weights.getRegion();
            result.reasons.add("同一社区：" + (region == null ? request.getRegionName() : region.getName()));
        } else {
            Region userRegion = user.getRegionId() == null ? null : regions.get(user.getRegionId());
            Region requestRegion = request.getRegionId() == null ? null : regions.get(request.getRegionId());
            if (userRegion != null && requestRegion != null
                    && userRegion.getCity() != null
                    && userRegion.getCity().equals(requestRegion.getCity())) {
                result.total += 3;
                result.reasons.add("同城不同社区");
            }
        }

        result.total = Math.min(100, result.total);
        return result;
    }

    private int overlapMinutes(LocalTime start1, LocalTime end1, LocalTime start2, LocalTime end2) {
        LocalTime start = start1.isAfter(start2) ? start1 : start2;
        LocalTime end = end1.isBefore(end2) ? end1 : end2;
        if (!start.isBefore(end)) {
            return 0;
        }
        return (int) java.time.Duration.between(start, end).toMinutes();
    }

    private Map<Long, Region> regionMap() {
        return regionMapper.findAll().stream()
                .collect(Collectors.toMap(Region::getId, region -> region));
    }

    private List<SkillResponse> toSkillResponses(List<UserSkill> skills) {
        return skills.stream()
                .map(skill -> SkillResponse.builder()
                        .id(skill.getId())
                        .categoryId(skill.getCategoryId())
                        .categoryName(skill.getCategoryName())
                        .tag(skill.getTag())
                        .skillLevel(skill.getSkillLevel())
                        .build())
                .toList();
    }

    private String serviceModeLabel(String mode) {
        return switch (mode) {
            case "ONLINE" -> "线上";
            case "OFFLINE" -> "线下";
            default -> "线上或线下";
        };
    }

    private static class ScoreResult {
        private int total;
        private boolean categoryMatched;
        private int tagOverlap;
        private final List<String> reasons = new ArrayList<>();
    }
}
