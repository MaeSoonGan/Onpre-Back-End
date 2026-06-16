package com.maesungan.onprem.event.member;

import java.time.OffsetDateTime;

/**
 * 온프렘 -> AWS 로 발행하는 회원 보안 상태 변화 이벤트.
 *
 * <p>자동정지/관리자정지/해제 결과 통지 및 명령 거부(ack)를 겸한다.
 * Kafka 메시지 key 는 {@code memberId} 로 발행하여 회원 단위 순서를 보장한다.</p>
 *
 * <ul>
 *     <li>{@code eventId} - 멱등키(UUID)</li>
 *     <li>{@code status} - 변경 후 상태. {@link MemberSecurityEventType#COMMAND_REJECTED} 인 경우
 *         변경되지 않은 현재 상태이며, 회원이 없거나 DELETED 면 {@code null} 일 수 있다.</li>
 *     <li>{@code commandId} - 관리자 명령 결과/거부일 때만 채움(자동정지는 {@code null})</li>
 *     <li>{@code reason} - {@code COMMAND_REJECTED} 시 사유코드 필수
 *         ({@code MEMBER_NOT_FOUND}/{@code MEMBER_DELETED}/{@code INVALID_TRANSITION})</li>
 *     <li>{@code occurredAt} - ISO-8601 (+09:00, KST)</li>
 * </ul>
 */
public record MemberSecurityEvent(
        String eventId,
        MemberSecurityEventType eventType,
        Long memberId,
        String loginId,
        MemberSecurityStatus status,
        int loginFailCount,
        String commandId,
        String reason,
        OffsetDateTime occurredAt
) {
}
