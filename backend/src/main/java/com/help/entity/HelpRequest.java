package com.help.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class HelpRequest {
    private Long id;
    private Long userId;
    private String title;
    private String description;
    private String requestType;
    private Long categoryId;
    private String tags;
    private Integer durationMinutes;
    private String serviceMode;
    private Long regionId;
    private String availableTimeDesc;
    private Integer availableWeekday;
    private LocalTime availableStartTime;
    private LocalTime availableEndTime;
    private String status;
    private Integer viewCount;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联查询字段
    private String categoryName;
    private String regionName;
    private String ownerNickname;
    private String ownerAvatarUrl;
}
