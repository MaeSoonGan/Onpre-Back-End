package com.maesungan.onprem.event.member;

import java.time.OffsetDateTime;

/**
 * AWS admin-service -> 온프렘 으로 발행하는 관리자 보안 명령(정지/해제).
 *
 * <p>Kafka 메시지 key 는 {@code memberId} 로 발행하여 회원 단위 순서를 보장한다.
 * {@code commandId} 는 멱등키이며, 온프렘은 동일 commandId 재수신 시 원장을 재변경하지 않고
 * 이전 결과를 재발행한다.</p>
 *
 * <ul>
 *     <li>{@code requestedAt} - ISO-8601 (+09:00, KST)</li>
 * </ul>
 */
public record MemberSecurityCommand(
        String commandId,
        MemberSecurityAction action,
        Long memberId,
        String operator,
        String reason,
        OffsetDateTime requestedAt
) {
}
