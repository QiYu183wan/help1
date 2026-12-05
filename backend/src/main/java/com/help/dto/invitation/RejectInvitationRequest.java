package com.help.dto.invitation;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RejectInvitationRequest {

    @Size(max = 255, message = "拒绝原因不能超过255个字符")
    private String reason;
}
