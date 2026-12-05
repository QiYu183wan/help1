package com.help.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Invitation {
    private Long id;
    private Long requestId;
    private Long inviterId;
    private Long inviteeId;
    private String message;
    private LocalDateTime proposedTime;
    private String status;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联查询字段
    private String requestTitle;
    private String requestType;
    private String inviterNickname;
    private String inviterAvatarUrl;
    private String inviteeNickname;
}
