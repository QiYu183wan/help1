package com.help.dto.review;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponse {
    private Long id;
    private Long recordId;
    private String requestTitle;
    private Long fromUserId;
    private String fromNickname;
    private Long toUserId;
    private String toNickname;
    private Integer rating;
    private String content;
    private LocalDateTime createdAt;
}
