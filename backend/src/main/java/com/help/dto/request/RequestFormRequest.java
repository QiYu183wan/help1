package com.help.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;
import java.util.List;

@Data
public class RequestFormRequest {

    @NotBlank(message = "标题不能为空")
    @Size(min = 5, max = 100, message = "标题长度需为5-100个字符")
    private String title;

    @NotBlank(message = "描述不能为空")
    @Size(min = 10, max = 2000, message = "描述长度需为10-2000个字符")
    private String description;

    @NotBlank(message = "需求类型不能为空")
    @Pattern(regexp = "SEEK_HELP|OFFER_HELP", message = "需求类型只能为 SEEK_HELP 或 OFFER_HELP")
    private String requestType;

    @NotNull(message = "技能分类不能为空")
    private Long categoryId;

    @Size(max = 5, message = "技能标签最多5个")
    private List<String> tags;

    @NotNull(message = "预计时长不能为空")
    @Min(value = 15, message = "预计时长不能少于15分钟")
    @Max(value = 60, message = "预计时长不能超过60分钟")
    private Integer durationMinutes;

    @NotBlank(message = "服务方式不能为空")
    @Pattern(regexp = "ONLINE|OFFLINE|BOTH", message = "服务方式只能为 ONLINE/OFFLINE/BOTH")
    private String serviceMode;

    @NotNull(message = "社区/区域不能为空")
    private Long regionId;

    @Size(max = 255, message = "可用时间描述不能超过255个字符")
    private String availableTimeDesc;

    @Min(value = 1, message = "星期取值为1-7")
    @Max(value = 7, message = "星期取值为1-7")
    private Integer availableWeekday;

    private LocalTime availableStartTime;

    private LocalTime availableEndTime;
}
