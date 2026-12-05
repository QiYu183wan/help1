package com.help.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.help.common.BusinessException;
import com.help.common.CacheKeys;
import com.help.common.ErrorCode;
import com.help.common.enums.AnnouncementStatus;
import com.help.dto.announcement.AnnouncementFormRequest;
import com.help.dto.announcement.AnnouncementResponse;
import com.help.entity.Announcement;
import com.help.mapper.AnnouncementMapper;
import com.help.service.AnnouncementService;
import com.help.service.CacheService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    private static final Duration TTL = Duration.ofMinutes(10);
    private static final int PUBLIC_LIMIT = 10;

    private final AnnouncementMapper announcementMapper;
    private final CacheService cacheService;

    public AnnouncementServiceImpl(AnnouncementMapper announcementMapper, CacheService cacheService) {
        this.announcementMapper = announcementMapper;
        this.cacheService = cacheService;
    }

    @Override
    public List<AnnouncementResponse> listPublished() {
        Optional<List<AnnouncementResponse>> cached =
                cacheService.get(CacheKeys.ANNOUNCEMENTS, new TypeReference<>() {
                });
        if (cached.isPresent()) {
            return cached.get();
        }
        List<AnnouncementResponse> rows = announcementMapper.listPublished(PUBLIC_LIMIT)
                .stream().map(this::toResponse).toList();
        cacheService.set(CacheKeys.ANNOUNCEMENTS, rows, TTL);
        return rows;
    }

    @Override
    public List<AnnouncementResponse> adminList() {
        return announcementMapper.adminListAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public AnnouncementResponse create(Long adminId, AnnouncementFormRequest request) {
        String status = request.getStatus() == null ? AnnouncementStatus.DRAFT.name() : request.getStatus();
        Announcement announcement = new Announcement();
        announcement.setTitle(request.getTitle().trim());
        announcement.setContent(request.getContent().trim());
        announcement.setStatus(status);
        announcement.setAdminId(adminId);
        announcement.setPublishedAt(AnnouncementStatus.PUBLISHED.name().equals(status)
                ? LocalDateTime.now() : null);
        announcementMapper.insert(announcement);
        cacheService.delete(CacheKeys.ANNOUNCEMENTS);
        return toResponse(announcementMapper.findById(announcement.getId()));
    }

    @Override
    @Transactional
    public AnnouncementResponse update(Long id, AnnouncementFormRequest request) {
        Announcement announcement = requireAnnouncement(id);
        String status = request.getStatus() == null ? announcement.getStatus() : request.getStatus();
        announcement.setTitle(request.getTitle().trim());
        announcement.setContent(request.getContent().trim());
        announcement.setStatus(status);
        if (AnnouncementStatus.PUBLISHED.name().equals(status) && announcement.getPublishedAt() == null) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        announcementMapper.update(announcement);
        cacheService.delete(CacheKeys.ANNOUNCEMENTS);
        return toResponse(announcementMapper.findById(id));
    }

    @Override
    @Transactional
    public AnnouncementResponse updateStatus(Long id, String status) {
        Announcement announcement = requireAnnouncement(id);
        if (!AnnouncementStatus.PUBLISHED.name().equals(status)
                && !AnnouncementStatus.OFFLINE.name().equals(status)
                && !AnnouncementStatus.DRAFT.name().equals(status)) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "公告状态不合法");
        }
        LocalDateTime publishedAt = announcement.getPublishedAt();
        if (AnnouncementStatus.PUBLISHED.name().equals(status) && publishedAt == null) {
            publishedAt = LocalDateTime.now();
        }
        announcementMapper.updateStatus(id, status, publishedAt);
        cacheService.delete(CacheKeys.ANNOUNCEMENTS);
        return toResponse(announcementMapper.findById(id));
    }

    private Announcement requireAnnouncement(Long id) {
        Announcement announcement = announcementMapper.findById(id);
        if (announcement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "公告不存在");
        }
        return announcement;
    }

    private AnnouncementResponse toResponse(Announcement announcement) {
        return AnnouncementResponse.builder()
                .id(announcement.getId())
                .title(announcement.getTitle())
                .content(announcement.getContent())
                .status(announcement.getStatus())
                .adminId(announcement.getAdminId())
                .adminNickname(announcement.getAdminNickname())
                .publishedAt(announcement.getPublishedAt())
                .createdAt(announcement.getCreatedAt())
                .updatedAt(announcement.getUpdatedAt())
                .build();
    }
}
