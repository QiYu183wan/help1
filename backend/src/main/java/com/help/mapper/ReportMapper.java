package com.help.mapper;

import com.help.entity.Report;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReportMapper {

    int insert(Report report);

    Report findById(@Param("id") Long id);

    int countPendingByReporterAndTarget(@Param("reporterId") Long reporterId,
                                        @Param("targetType") String targetType,
                                        @Param("targetId") Long targetId);

    List<Report> listByReporter(@Param("reporterId") Long reporterId,
                                @Param("offset") int offset,
                                @Param("size") int size);

    long countByReporter(@Param("reporterId") Long reporterId);

    List<Report> adminSearch(@Param("status") String status,
                             @Param("offset") int offset,
                             @Param("size") int size);

    long adminCount(@Param("status") String status);

    int updateHandle(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("handlerId") Long handlerId,
                     @Param("handleResult") String handleResult,
                     @Param("handledAt") LocalDateTime handledAt);

    long countPending();
}
