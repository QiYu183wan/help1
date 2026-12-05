package com.help.service;

import com.help.common.PageResult;
import com.help.dto.record.HelpRecordResponse;
import com.help.entity.HelpRecord;

public interface RecordService {

    PageResult<HelpRecordResponse> listMine(Long userId, String status, Integer page, Integer size);

    HelpRecordResponse getDetail(Long id, Long userId);

    HelpRecordResponse confirm(Long id, Long userId);

    HelpRecordResponse toResponse(HelpRecord record, Long viewerId);
}
