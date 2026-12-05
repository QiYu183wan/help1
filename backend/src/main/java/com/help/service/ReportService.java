package com.help.service;

import com.help.common.PageResult;
import com.help.dto.report.CreateReportRequest;
import com.help.dto.report.HandleReportRequest;
import com.help.dto.report.ReportResponse;

public interface ReportService {

    ReportResponse create(Long userId, CreateReportRequest request);

    PageResult<ReportResponse> listMine(Long userId, Integer page, Integer size);

    PageResult<ReportResponse> adminList(String status, Integer page, Integer size);

    ReportResponse handle(Long adminId, Long reportId, HandleReportRequest request);
}
