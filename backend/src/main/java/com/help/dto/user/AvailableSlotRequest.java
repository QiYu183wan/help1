package com.help.dto.user;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;

@Data
public class AvailableSlotRequest {

    @NotNull(message = "星期不能为空")
    @Min(value = 1, message = "星期取值为1-7")
    @Max(value = 7, message = "星期取值为1-7")
    private Integer weekday;

    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalTime endTime;
}
