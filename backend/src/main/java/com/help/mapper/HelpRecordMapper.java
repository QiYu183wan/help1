package com.help.mapper;

import com.help.entity.HelpRecord;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface HelpRecordMapper {

    int insert(HelpRecord record);

    HelpRecord findById(@Param("id") Long id);

    HelpRecord findByInvitationId(@Param("invitationId") Long invitationId);

    List<HelpRecord> listByUser(@Param("userId") Long userId,
                                @Param("status") String status,
                                @Param("offset") int offset,
                                @Param("size") int size);

    long countByUser(@Param("userId") Long userId, @Param("status") String status);

    int updateConfirmation(@Param("id") Long id,
                           @Param("seekerConfirmed") boolean seekerConfirmed,
                           @Param("helperConfirmed") boolean helperConfirmed,
                           @Param("status") String status,
                           @Param("finishedAt") LocalDateTime finishedAt);

    long countAll();

    long countCompletedByUser(@Param("userId") Long userId);
}
