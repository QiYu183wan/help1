package com.help.dto.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateReportRequest {

    @NotBlank(message = "举报对象类型不能为空")
    @Pattern(regexp = "REQUEST|USER", message = "举报对象类型只能为 REQUEST 或 USER")
    private String targetType;

    @NotNull(message = "举报对象ID不能为空")
    private Long targetId;

    @NotBlank(message = "举报原因不能为空")
    @Size(max = 64, message = "举报原因不能超过64个字符")
    private String reason;

    @Size(max = 500, message = "补充说明不能超过500个字符")
    private String description;
}
