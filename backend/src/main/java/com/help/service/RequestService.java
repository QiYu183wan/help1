package com.help.service;

import com.help.common.PageResult;
import com.help.dto.request.RequestDetailResponse;
import com.help.dto.request.RequestFormRequest;
import com.help.dto.request.RequestSummaryResponse;
import com.help.entity.HelpRequest;

public interface RequestService {

    PageResult<RequestSummaryResponse> search(String keyword, String requestType, Long categoryId,
                                              Long regionId, String serviceMode, String status,
                                              String sort, Integer page, Integer size);

    PageResult<RequestSummaryResponse> myRequests(Long userId, String status, Integer page, Integer size);

    PageResult<RequestSummaryResponse> adminSearch(String keyword, String requestType, Long categoryId,
                                                   Long regionId, String serviceMode, String status,
                                                   Integer page, Integer size);

    RequestDetailResponse getDetail(Long id, Long viewerId, boolean admin);

    RequestDetailResponse create(Long userId, RequestFormRequest request);

    RequestDetailResponse update(Long userId, Long id, RequestFormRequest request);

    void cancel(Long userId, Long id);

    void hide(Long id);

    void restore(Long id);

    RequestSummaryResponse toSummary(HelpRequest request);
}
