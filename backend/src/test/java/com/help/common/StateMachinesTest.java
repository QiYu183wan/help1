package com.help.common;

import com.help.common.enums.InvitationStatus;
import com.help.common.enums.RecordStatus;
import com.help.common.enums.RequestStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StateMachinesTest {

    @Test
    @DisplayName("需求正常流程：待匹配→邀约中→进行中→已完成")
    void requestHappyPath() {
        assertDoesNotThrow(() -> StateMachines.checkRequest(RequestStatus.PENDING_MATCH, RequestStatus.INVITING));
        assertDoesNotThrow(() -> StateMachines.checkRequest(RequestStatus.INVITING, RequestStatus.IN_PROGRESS));
        assertDoesNotThrow(() -> StateMachines.checkRequest(RequestStatus.IN_PROGRESS, RequestStatus.COMPLETED));
    }

    @Test
    @DisplayName("需求不能从待匹配直接跳到已完成")
    void requestCannotSkipToCompleted() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> StateMachines.checkRequest(RequestStatus.PENDING_MATCH, RequestStatus.COMPLETED));
        assertEquals(ErrorCode.STATE_CONFLICT, ex.getErrorCode());
    }

    @Test
    @DisplayName("已完成和已取消是终态，不能继续流转")
    void requestTerminalStates() {
        assertThrows(BusinessException.class,
                () -> StateMachines.checkRequest(RequestStatus.COMPLETED, RequestStatus.IN_PROGRESS));
        assertThrows(BusinessException.class,
                () -> StateMachines.checkRequest(RequestStatus.CANCELLED, RequestStatus.PENDING_MATCH));
    }

    @Test
    @DisplayName("被隐藏的需求只能恢复到待匹配")
    void hiddenRequestCanOnlyRestore() {
        assertDoesNotThrow(() -> StateMachines.checkRequest(RequestStatus.HIDDEN, RequestStatus.PENDING_MATCH));
        assertThrows(BusinessException.class,
                () -> StateMachines.checkRequest(RequestStatus.HIDDEN, RequestStatus.COMPLETED));
    }

    @Test
    @DisplayName("邀约只有待处理可以接受、拒绝或撤回")
    void invitationTransitions() {
        assertDoesNotThrow(() -> StateMachines.checkInvitation(InvitationStatus.PENDING, InvitationStatus.ACCEPTED));
        assertDoesNotThrow(() -> StateMachines.checkInvitation(InvitationStatus.PENDING, InvitationStatus.REJECTED));
        assertDoesNotThrow(() -> StateMachines.checkInvitation(InvitationStatus.PENDING, InvitationStatus.WITHDRAWN));
        assertDoesNotThrow(() -> StateMachines.checkInvitation(InvitationStatus.ACCEPTED, InvitationStatus.COMPLETED));
        assertThrows(BusinessException.class,
                () -> StateMachines.checkInvitation(InvitationStatus.REJECTED, InvitationStatus.ACCEPTED));
        assertThrows(BusinessException.class,
                () -> StateMachines.checkInvitation(InvitationStatus.PENDING, InvitationStatus.COMPLETED));
    }

    @Test
    @DisplayName("互助记录必须经过待双方确认才能完成")
    void recordTransitions() {
        assertDoesNotThrow(() -> StateMachines.checkRecord(RecordStatus.IN_PROGRESS, RecordStatus.PENDING_CONFIRM));
        assertDoesNotThrow(() -> StateMachines.checkRecord(RecordStatus.PENDING_CONFIRM, RecordStatus.COMPLETED));
        assertThrows(BusinessException.class,
                () -> StateMachines.checkRecord(RecordStatus.IN_PROGRESS, RecordStatus.COMPLETED));
        assertThrows(BusinessException.class,
                () -> StateMachines.checkRecord(RecordStatus.COMPLETED, RecordStatus.PENDING_CONFIRM));
    }
}
