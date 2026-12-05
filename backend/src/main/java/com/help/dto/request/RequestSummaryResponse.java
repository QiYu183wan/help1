package com.help.dto.request;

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
public class RequestSummaryResponse {
    private Long id;
    private String title;
    private String requestType;
    private Long categoryId;
    private String categoryName;
    private List<String> tags;
    private Integer durationMinutes;
    private String serviceMode;
    private Long regionId;
    private String regionName;
    private String status;
    private Long ownerId;
    private String ownerNickname;
    private String ownerAvatarUrl;
    private Integer viewCount;
    private LocalDateTime createdAt;
}
