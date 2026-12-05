package com.help.service;

import com.help.dto.match.MatchCandidateResponse;
import com.help.dto.match.MatchRequestResponse;

import java.util.List;

public interface MatchService {

    List<MatchCandidateResponse> candidates(Long requestId, Long viewerId, boolean admin);

    List<MatchRequestResponse> forMe(Long userId);
}
