package com.help.mapper;

import com.help.entity.Review;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ReviewMapper {

    int insert(Review review);

    Review findByRecordAndFrom(@Param("recordId") Long recordId,
                               @Param("fromUserId") Long fromUserId);

    int countByRecordAndFrom(@Param("recordId") Long recordId,
                             @Param("fromUserId") Long fromUserId);

    List<Review> listByToUser(@Param("userId") Long userId,
                              @Param("offset") int offset,
                              @Param("size") int size);

    long countByToUser(@Param("userId") Long userId);

    Double avgRatingByToUser(@Param("userId") Long userId);

    List<Review> listByRecord(@Param("recordId") Long recordId);

    long countAll();

    Double avgRatingAll();
}
