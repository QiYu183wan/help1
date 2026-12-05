package com.help.dto.record;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HelpRecordResponse {
    private Long id;
    private Long requestId;
    private String requestTitle;
    private Long invitationId;
    private Long seekerId;
    private String seekerNickname;
    private Long helperId;
    private String helperNickname;
    private String status;
    private Boolean seekerConfirmed;
    private Boolean helperConfirmed;
    private String myRole;
    private Boolean canReview;
    private Boolean reviewed;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
