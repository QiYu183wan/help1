package com.help.service;

import com.help.dto.announcement.AnnouncementFormRequest;
import com.help.dto.announcement.AnnouncementResponse;

import java.util.List;

public interface AnnouncementService {

    List<AnnouncementResponse> listPublished();

    List<AnnouncementResponse> adminList();

    AnnouncementResponse create(Long adminId, AnnouncementFormRequest request);

    AnnouncementResponse update(Long id, AnnouncementFormRequest request);

    AnnouncementResponse updateStatus(Long id, String status);
}
