package com.help.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UpdateUserStatusRequest {

    @NotBlank(message = "账号状态不能为空")
    @Pattern(regexp = "ACTIVE|DISABLED", message = "账号状态只能为 ACTIVE 或 DISABLED")
    private String status;
}
