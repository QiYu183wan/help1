package com.help.dto.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HandleReportRequest {

    @NotBlank(message = "处理结果状态不能为空")
    @Pattern(regexp = "PROCESSED|REJECTED", message = "处理状态只能为 PROCESSED 或 REJECTED")
    private String status;

    @NotBlank(message = "处理说明不能为空")
    @Size(max = 500, message = "处理说明不能超过500个字符")
    private String handleResult;

    private Boolean hideTarget;
    private Boolean disableTarget;
}
