package com.help.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private Long id;
    private String username;
    private String nickname;
    private String email;
    private String phone;
    private String avatarUrl;
    private String bio;
    private Long regionId;
    private String regionName;
    private String serviceModePref;
    private List<String> roles;
    private List<SkillResponse> skills;
    private List<AvailableSlotResponse> availableSlots;
    private LocalDateTime createdAt;
}
