package com.help.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Review {
    private Long id;
    private Long recordId;
    private Long fromUserId;
    private Long toUserId;
    private Integer rating;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联查询字段
    private String fromNickname;
    private String toNickname;
    private String requestTitle;
}
