package com.help.mapper;

import com.help.dto.user.AvailableSlotRequest;
import com.help.entity.UserAvailableSlot;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserAvailableSlotMapper {

    List<UserAvailableSlot> findByUserId(@Param("userId") Long userId);

    List<UserAvailableSlot> findByUserIds(@Param("userIds") List<Long> userIds);

    int deleteByUserId(@Param("userId") Long userId);

    int insertBatch(@Param("userId") Long userId, @Param("list") List<AvailableSlotRequest> list);
}
