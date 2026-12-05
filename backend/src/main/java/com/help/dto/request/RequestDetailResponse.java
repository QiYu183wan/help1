package com.help.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestDetailResponse {
    private Long id;
    private Long ownerId;
    private String ownerNickname;
    private String ownerAvatarUrl;
    private String title;
    private String description;
    private String requestType;
    private Long categoryId;
    private String categoryName;
    private List<String> tags;
    private Integer durationMinutes;
    private String serviceMode;
    private Long regionId;
    private String regionName;
    private String availableTimeDesc;
    private Integer availableWeekday;
    private LocalTime availableStartTime;
    private LocalTime availableEndTime;
    private String status;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
