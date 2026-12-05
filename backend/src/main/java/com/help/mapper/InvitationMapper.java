package com.help.mapper;

import com.help.entity.Invitation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface InvitationMapper {

    int insert(Invitation invitation);

    Invitation findById(@Param("id") Long id);

    int countPendingByRequestAndInviter(@Param("requestId") Long requestId,
                                        @Param("inviterId") Long inviterId);

    List<Invitation> listReceived(@Param("userId") Long userId,
                                  @Param("status") String status,
                                  @Param("offset") int offset,
                                  @Param("size") int size);

    long countReceived(@Param("userId") Long userId, @Param("status") String status);

    List<Invitation> listSent(@Param("userId") Long userId,
                              @Param("status") String status,
                              @Param("offset") int offset,
                              @Param("size") int size);

    long countSent(@Param("userId") Long userId, @Param("status") String status);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("rejectReason") String rejectReason);

    int rejectPendingByRequest(@Param("requestId") Long requestId,
                               @Param("excludeId") Long excludeId,
                               @Param("reason") String reason);

    int countPendingByRequest(@Param("requestId") Long requestId);

    List<Invitation> findByRequestId(@Param("requestId") Long requestId);
}
