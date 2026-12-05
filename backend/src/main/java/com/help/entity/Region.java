package com.help.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Region {
    private Long id;
    private String name;
    private String city;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
