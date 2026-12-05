package com.help.dto.invitation;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateInvitationRequest {

    @Size(max = 500, message = "邀约留言不能超过500个字符")
    private String message;

    private LocalDateTime proposedTime;
}
