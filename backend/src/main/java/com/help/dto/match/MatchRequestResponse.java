package com.help.dto.match;

import com.help.dto.request.RequestSummaryResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchRequestResponse {
    private RequestSummaryResponse request;
    private Integer score;
    private List<String> reasons;
}
