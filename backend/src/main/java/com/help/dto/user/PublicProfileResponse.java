package com.help.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 公开主页：不包含邮箱、手机号等敏感信息。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicProfileResponse {
    private Long id;
    private String nickname;
    private String avatarUrl;
    private String bio;
    private Long regionId;
    private String regionName;
    private String serviceModePref;
    private List<SkillResponse> skills;
    private LocalDateTime createdAt;
}
