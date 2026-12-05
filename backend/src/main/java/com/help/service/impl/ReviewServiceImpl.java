package com.help.service.impl;

import com.help.common.BusinessException;
import com.help.common.ErrorCode;
import com.help.common.PageQuery;
import com.help.common.PageResult;
import com.help.dto.review.CreateReviewRequest;
import com.help.dto.review.ReviewResponse;
import com.help.entity.HelpRecord;
import com.help.entity.Review;
import com.help.mapper.HelpRecordMapper;
import com.help.mapper.ReviewMapper;
import com.help.service.ReviewService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final HelpRecordMapper recordMapper;

    public ReviewServiceImpl(ReviewMapper reviewMapper, HelpRecordMapper recordMapper) {
        this.reviewMapper = reviewMapper;
        this.recordMapper = recordMapper;
    }

    @Override
    @Transactional
    public ReviewResponse create(Long userId, Long recordId, CreateReviewRequest request) {
        HelpRecord record = recordMapper.findById(recordId);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "互助记录不存在");
        }
        if (!"COMPLETED".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "互助完成后才能评价");
        }
        Long toUserId;
        if (record.getSeekerId().equals(userId)) {
            toUserId = record.getHelperId();
        } else if (record.getHelperId().equals(userId)) {
            toUserId = record.getSeekerId();
        } else {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有互助双方可以评价");
        }
        if (reviewMapper.countByRecordAndFrom(recordId, userId) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_OPERATION, "你已评价过本次互助");
        }

        Review review = new Review();
        review.setRecordId(recordId);
        review.setFromUserId(userId);
        review.setToUserId(toUserId);
        review.setRating(request.getRating());
        review.setContent(request.getContent() == null ? null : request.getContent().trim());
        reviewMapper.insert(review);
        return toResponse(reviewMapper.findByRecordAndFrom(recordId, userId));
    }

    @Override
    public PageResult<ReviewResponse> listByUser(Long userId, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        List<Review> rows = reviewMapper.listByToUser(userId, pageQuery.getOffset(), pageQuery.getSize());
        long total = reviewMapper.countByToUser(userId);
        return PageResult.of(rows.stream().map(this::toResponse).toList(), total,
                pageQuery.getPage(), pageQuery.getSize());
    }

    @Override
    public List<ReviewResponse> listByRecord(Long recordId, Long viewerId) {
        HelpRecord record = recordMapper.findById(recordId);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "互助记录不存在");
        }
        if (!record.getSeekerId().equals(viewerId) && !record.getHelperId().equals(viewerId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有互助双方可以查看评价");
        }
        return reviewMapper.listByRecord(recordId).stream().map(this::toResponse).toList();
    }

    private ReviewResponse toResponse(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .recordId(review.getRecordId())
                .requestTitle(review.getRequestTitle())
                .fromUserId(review.getFromUserId())
                .fromNickname(review.getFromNickname())
                .toUserId(review.getToUserId())
                .toNickname(review.getToNickname())
                .rating(review.getRating())
                .content(review.getContent())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
