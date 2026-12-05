package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.ErrorCode;
import com.help.dto.user.AvailableSlotRequest;
import com.help.dto.user.AvailableSlotResponse;
import com.help.dto.user.PublicProfileResponse;
import com.help.dto.user.SkillItemRequest;
import com.help.dto.user.SkillResponse;
import com.help.dto.user.UpdateProfileRequest;
import com.help.dto.user.UserProfileResponse;
import com.help.entity.Region;
import com.help.entity.SkillCategory;
import com.help.entity.User;
import com.help.entity.UserAvailableSlot;
import com.help.entity.UserSkill;
import com.help.mapper.RegionMapper;
import com.help.mapper.SkillCategoryMapper;
import com.help.mapper.UserAvailableSlotMapper;
import com.help.mapper.UserMapper;
import com.help.mapper.UserSkillMapper;
import com.help.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final RegionMapper regionMapper;
    private final SkillCategoryMapper skillCategoryMapper;
    private final UserSkillMapper userSkillMapper;
    private final UserAvailableSlotMapper slotMapper;

    public UserServiceImpl(UserMapper userMapper,
                           RegionMapper regionMapper,
                           SkillCategoryMapper skillCategoryMapper,
                           UserSkillMapper userSkillMapper,
                           UserAvailableSlotMapper slotMapper) {
        this.userMapper = userMapper;
        this.regionMapper = regionMapper;
        this.skillCategoryMapper = skillCategoryMapper;
        this.userSkillMapper = userSkillMapper;
        this.slotMapper = slotMapper;
    }

    @Override
    public UserProfileResponse getMyProfile(Long userId) {
        User user = requireUser(userId);
        return buildProfile(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateMyProfile(Long userId, UpdateProfileRequest request) {
        User user = requireUser(userId);

        String email = normalize(request.getEmail());
        if (email != null && userMapper.countByEmailExcludingId(email, userId) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "邮箱已被其他账号使用");
        }
        String phone = normalize(request.getPhone());
        if (phone != null && userMapper.countByPhoneExcludingId(phone, userId) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "手机号已被其他账号使用");
        }
        if (request.getRegionId() != null) {
            Region region = regionMapper.findById(request.getRegionId());
            if (region == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "所在社区不存在");
            }
        }

        user.setNickname(request.getNickname().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setBio(normalize(request.getBio()));
        user.setAvatarUrl(normalize(request.getAvatarUrl()));
        user.setRegionId(request.getRegionId());
        if (request.getServiceModePref() != null) {
            user.setServiceModePref(request.getServiceModePref());
        }
        userMapper.updateProfile(user);

        return buildProfile(requireUser(userId));
    }

    @Override
    public PublicProfileResponse getPublicProfile(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        Region region = user.getRegionId() == null ? null : regionMapper.findById(user.getRegionId());
        return PublicProfileResponse.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .avatarUrl(user.getAvatarUrl())
                .bio(user.getBio())
                .regionId(user.getRegionId())
                .regionName(region == null ? null : region.getName())
                .serviceModePref(user.getServiceModePref())
                .skills(toSkillResponses(userSkillMapper.findByUserId(userId)))
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Override
    public List<SkillResponse> getSkills(Long userId) {
        return toSkillResponses(userSkillMapper.findByUserId(userId));
    }

    @Override
    @Transactional
    public List<SkillResponse> replaceSkills(Long userId, List<SkillItemRequest> skills) {
        requireUser(userId);

        List<SkillItemRequest> normalized = new ArrayList<>();
        Set<String> uniqueKeys = new HashSet<>();
        for (SkillItemRequest item : skills) {
            SkillCategory category = skillCategoryMapper.findById(item.getCategoryId());
            if (category == null || !"ENABLED".equals(category.getStatus())) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "技能分类不存在或已禁用");
            }
            String tag = item.getTag().trim();
            String key = item.getCategoryId() + "::" + tag;
            if (!uniqueKeys.add(key)) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "同一分类下技能标签不能重复");
            }
            SkillItemRequest copy = new SkillItemRequest();
            copy.setCategoryId(item.getCategoryId());
            copy.setTag(tag);
            copy.setSkillLevel(item.getSkillLevel() == null ? "INTERMEDIATE" : item.getSkillLevel());
            normalized.add(copy);
        }

        userSkillMapper.deleteByUserId(userId);
        if (!normalized.isEmpty()) {
            userSkillMapper.insertBatch(userId, normalized);
        }
        return toSkillResponses(userSkillMapper.findByUserId(userId));
    }

    @Override
    public List<AvailableSlotResponse> getAvailableSlots(Long userId) {
        return toSlotResponses(slotMapper.findByUserId(userId));
    }

    @Override
    @Transactional
    public List<AvailableSlotResponse> replaceAvailableSlots(Long userId, List<AvailableSlotRequest> slots) {
        requireUser(userId);

        Set<String> uniqueKeys = new HashSet<>();
        for (AvailableSlotRequest slot : slots) {
            if (!slot.getStartTime().isBefore(slot.getEndTime())) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "开始时间必须早于结束时间");
            }
            String key = slot.getWeekday() + "::" + slot.getStartTime() + "::" + slot.getEndTime();
            if (!uniqueKeys.add(key)) {
                throw new BusinessException(ErrorCode.INVALID_PARAM, "可用时间段不能重复");
            }
        }

        slotMapper.deleteByUserId(userId);
        if (!slots.isEmpty()) {
            slotMapper.insertBatch(userId, slots);
        }
        return toSlotResponses(slotMapper.findByUserId(userId));
    }

    private User requireUser(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null || "DELETED".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private UserProfileResponse buildProfile(User user) {
        Region region = user.getRegionId() == null ? null : regionMapper.findById(user.getRegionId());
        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .bio(user.getBio())
                .regionId(user.getRegionId())
                .regionName(region == null ? null : region.getName())
                .serviceModePref(user.getServiceModePref())
                .roles(userMapper.findRoleCodesByUserId(user.getId()))
                .skills(toSkillResponses(userSkillMapper.findByUserId(user.getId())))
                .availableSlots(toSlotResponses(slotMapper.findByUserId(user.getId())))
                .createdAt(user.getCreatedAt())
                .build();
    }

    private List<SkillResponse> toSkillResponses(List<UserSkill> skills) {
        List<SkillResponse> result = new ArrayList<>(skills.size());
        for (UserSkill skill : skills) {
            result.add(SkillResponse.builder()
                    .id(skill.getId())
                    .categoryId(skill.getCategoryId())
                    .categoryName(skill.getCategoryName())
                    .tag(skill.getTag())
                    .skillLevel(skill.getSkillLevel())
                    .build());
        }
        return result;
    }

    private List<AvailableSlotResponse> toSlotResponses(List<UserAvailableSlot> slots) {
        List<AvailableSlotResponse> result = new ArrayList<>(slots.size());
        for (UserAvailableSlot slot : slots) {
            result.add(AvailableSlotResponse.builder()
                    .id(slot.getId())
                    .weekday(slot.getWeekday())
                    .startTime(slot.getStartTime())
                    .endTime(slot.getEndTime())
                    .build());
        }
        return result;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
