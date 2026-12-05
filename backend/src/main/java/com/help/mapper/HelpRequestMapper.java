package com.help.mapper;

import com.help.entity.HelpRequest;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface HelpRequestMapper {

    int insert(HelpRequest request);

    int update(HelpRequest request);

    HelpRequest findById(@Param("id") Long id);

    HelpRequest findStatusById(@Param("id") Long id);

    int incrementViewCount(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    List<HelpRequest> search(@Param("keyword") String keyword,
                             @Param("requestType") String requestType,
                             @Param("categoryId") Long categoryId,
                             @Param("regionId") Long regionId,
                             @Param("serviceMode") String serviceMode,
                             @Param("status") String status,
                             @Param("ownerId") Long ownerId,
                             @Param("visibleOnly") boolean visibleOnly,
                             @Param("sort") String sort,
                             @Param("offset") int offset,
                             @Param("size") int size);

    long countSearch(@Param("keyword") String keyword,
                     @Param("requestType") String requestType,
                     @Param("categoryId") Long categoryId,
                     @Param("regionId") Long regionId,
                     @Param("serviceMode") String serviceMode,
                     @Param("status") String status,
                     @Param("ownerId") Long ownerId,
                     @Param("visibleOnly") boolean visibleOnly);

    List<HelpRequest> findMatchable(@Param("excludeUserId") Long excludeUserId,
                                    @Param("limit") int limit);

    long countAll();

    long countByStatus(@Param("status") String status);

    List<Map<String, Object>> countGroupByStatus();

    List<Map<String, Object>> countGroupByType();

    long countCompletedByUser(@Param("userId") Long userId);
}
