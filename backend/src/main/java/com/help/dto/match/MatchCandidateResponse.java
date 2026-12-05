package com.help.dto.match;

import com.help.dto.user.SkillResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchCandidateResponse {
    private Long userId;
    private String nickname;
    private String avatarUrl;
    private String bio;
    private Long regionId;
    private String regionName;
    private String serviceModePref;
    private List<SkillResponse> skills;
    private Integer score;
    private List<String> reasons;
}
