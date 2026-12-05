package com.help.dto.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponse {
    private Long id;
    private Long reporterId;
    private String reporterNickname;
    private String targetType;
    private Long targetId;
    private String targetTitle;
    private String reason;
    private String description;
    private String status;
    private Long handlerId;
    private String handlerNickname;
    private String handleResult;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;
}
