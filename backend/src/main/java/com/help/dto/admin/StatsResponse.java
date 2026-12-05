package com.help.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsResponse {
    private long userCount;
    private long activeUserCount;
    private long requestCount;
    private long completedRequestCount;
    private long recordCount;
    private long reviewCount;
    private long pendingReportCount;
    private double averageRating;
    private Map<String, Long> requestStatusCounts;
    private Map<String, Long> requestTypeCounts;
}
