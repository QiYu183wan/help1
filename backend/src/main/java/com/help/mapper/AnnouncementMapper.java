package com.help.mapper;

import com.help.entity.Announcement;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AnnouncementMapper {

    int insert(Announcement announcement);

    int update(Announcement announcement);

    Announcement findById(@Param("id") Long id);

    List<Announcement> listPublished(@Param("limit") int limit);

    List<Announcement> adminListAll();

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("publishedAt") LocalDateTime publishedAt);
}
