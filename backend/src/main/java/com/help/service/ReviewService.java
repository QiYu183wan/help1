package com.help.service;

import com.help.common.PageResult;
import com.help.dto.review.CreateReviewRequest;
import com.help.dto.review.ReviewResponse;

import java.util.List;

public interface ReviewService {

    ReviewResponse create(Long userId, Long recordId, CreateReviewRequest request);

    PageResult<ReviewResponse> listByUser(Long userId, Integer page, Integer size);

    List<ReviewResponse> listByRecord(Long recordId, Long viewerId);
}
