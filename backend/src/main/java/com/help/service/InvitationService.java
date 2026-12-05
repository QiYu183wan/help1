package com.help.service;

import com.help.common.PageResult;
import com.help.dto.invitation.CreateInvitationRequest;
import com.help.dto.invitation.InvitationResponse;
import com.help.dto.record.HelpRecordResponse;

public interface InvitationService {

    InvitationResponse create(Long userId, Long requestId, CreateInvitationRequest request);

    HelpRecordResponse accept(Long userId, Long invitationId);

    InvitationResponse reject(Long userId, Long invitationId, String reason);

    InvitationResponse withdraw(Long userId, Long invitationId);

    PageResult<InvitationResponse> received(Long userId, String status, Integer page, Integer size);

    PageResult<InvitationResponse> sent(Long userId, String status, Integer page, Integer size);
}
