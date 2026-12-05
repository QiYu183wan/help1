package com.help.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HelpRecord {
    private Long id;
    private Long requestId;
    private Long invitationId;
    private Long seekerId;
    private Long helperId;
    private String status;
    private Integer seekerConfirmed;
    private Integer helperConfirmed;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联查询字段
    private String requestTitle;
    private String seekerNickname;
    private String helperNickname;
}
