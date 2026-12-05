package com.help.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserSkill {
    private Long id;
    private Long userId;
    private Long categoryId;
    private String tag;
    private String skillLevel;
    private String categoryName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
