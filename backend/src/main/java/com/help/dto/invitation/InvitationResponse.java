package com.help.dto.invitation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvitationResponse {
    private Long id;
    private Long requestId;
    private String requestTitle;
    private String requestType;
    private Long inviterId;
    private String inviterNickname;
    private String inviterAvatarUrl;
    private Long inviteeId;
    private String inviteeNickname;
    private String message;
    private LocalDateTime proposedTime;
    private String status;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
