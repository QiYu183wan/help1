package com.help.service;

import com.help.dto.user.AvailableSlotRequest;
import com.help.dto.user.AvailableSlotResponse;
import com.help.dto.user.PublicProfileResponse;
import com.help.dto.user.SkillItemRequest;
import com.help.dto.user.SkillResponse;
import com.help.dto.user.UpdateProfileRequest;
import com.help.dto.user.UserProfileResponse;

import java.util.List;

public interface UserService {

    UserProfileResponse getMyProfile(Long userId);

    UserProfileResponse updateMyProfile(Long userId, UpdateProfileRequest request);

    PublicProfileResponse getPublicProfile(Long userId);

    List<SkillResponse> getSkills(Long userId);

    List<SkillResponse> replaceSkills(Long userId, List<SkillItemRequest> skills);

    List<AvailableSlotResponse> getAvailableSlots(Long userId);

    List<AvailableSlotResponse> replaceAvailableSlots(Long userId, List<AvailableSlotRequest> slots);
}
