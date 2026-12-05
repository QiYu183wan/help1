package com.help.common;

import com.help.common.enums.InvitationStatus;
import com.help.common.enums.RecordStatus;
import com.help.common.enums.RequestStatus;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 状态机校验：所有状态变更必须先经过这里，禁止接口直接跳状态。
 */
public final class StateMachines {

    private static final Map<RequestStatus, Set<RequestStatus>> REQUEST_TRANSITIONS =
            new EnumMap<>(RequestStatus.class);
    private static final Map<InvitationStatus, Set<InvitationStatus>> INVITATION_TRANSITIONS =
            new EnumMap<>(InvitationStatus.class);
    private static final Map<RecordStatus, Set<RecordStatus>> RECORD_TRANSITIONS =
            new EnumMap<>(RecordStatus.class);

    static {
        REQUEST_TRANSITIONS.put(RequestStatus.PENDING_MATCH,
                EnumSet.of(RequestStatus.INVITING, RequestStatus.CANCELLED, RequestStatus.HIDDEN));
        REQUEST_TRANSITIONS.put(RequestStatus.INVITING,
                EnumSet.of(RequestStatus.PENDING_MATCH, RequestStatus.IN_PROGRESS,
                        RequestStatus.CANCELLED, RequestStatus.HIDDEN));
        REQUEST_TRANSITIONS.put(RequestStatus.IN_PROGRESS,
                EnumSet.of(RequestStatus.COMPLETED));
        REQUEST_TRANSITIONS.put(RequestStatus.HIDDEN,
                EnumSet.of(RequestStatus.PENDING_MATCH));
        REQUEST_TRANSITIONS.put(RequestStatus.COMPLETED, EnumSet.noneOf(RequestStatus.class));
        REQUEST_TRANSITIONS.put(RequestStatus.CANCELLED, EnumSet.noneOf(RequestStatus.class));

        INVITATION_TRANSITIONS.put(InvitationStatus.PENDING,
                EnumSet.of(InvitationStatus.ACCEPTED, InvitationStatus.REJECTED,
                        InvitationStatus.WITHDRAWN));
        INVITATION_TRANSITIONS.put(InvitationStatus.ACCEPTED, EnumSet.of(InvitationStatus.COMPLETED));
        INVITATION_TRANSITIONS.put(InvitationStatus.REJECTED, EnumSet.noneOf(InvitationStatus.class));
        INVITATION_TRANSITIONS.put(InvitationStatus.WITHDRAWN, EnumSet.noneOf(InvitationStatus.class));
        INVITATION_TRANSITIONS.put(InvitationStatus.COMPLETED, EnumSet.noneOf(InvitationStatus.class));

        RECORD_TRANSITIONS.put(RecordStatus.IN_PROGRESS, EnumSet.of(RecordStatus.PENDING_CONFIRM));
        RECORD_TRANSITIONS.put(RecordStatus.PENDING_CONFIRM, EnumSet.of(RecordStatus.COMPLETED));
        RECORD_TRANSITIONS.put(RecordStatus.COMPLETED, EnumSet.noneOf(RecordStatus.class));
    }

    private StateMachines() {
    }

    public static void checkRequest(RequestStatus from, RequestStatus to) {
        check("需求", from, to, REQUEST_TRANSITIONS);
    }

    public static void checkInvitation(InvitationStatus from, InvitationStatus to) {
        check("邀约", from, to, INVITATION_TRANSITIONS);
    }

    public static void checkRecord(RecordStatus from, RecordStatus to) {
        check("互助记录", from, to, RECORD_TRANSITIONS);
    }

    private static <E extends Enum<E>> void check(String name, E from, E to, Map<E, Set<E>> map) {
        Set<E> allowed = map.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT,
                    name + "状态不能从 " + from + " 变更为 " + to);
        }
    }
}
