package com.help.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SkillCategory {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String status;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
