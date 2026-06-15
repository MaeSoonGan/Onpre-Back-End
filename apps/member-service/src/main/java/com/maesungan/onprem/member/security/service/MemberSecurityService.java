package com.maesungan.onprem.member.security.service;

import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.member.MemberSecurityAction;
import com.maesungan.onprem.event.member.MemberSecurityCommand;
import com.maesungan.onprem.event.member.MemberSecurityEvent;
import com.maesungan.onprem.event.member.MemberSecurityEventType;
import com.maesungan.onprem.event.member.MemberSecurityStatus;
import com.maesungan.onprem.member.security.event.MemberSecurityEventPublisher;
import com.maesungan.onprem.member.signup.entity.Member;
import com.maesungan.onprem.member.signup.entity.MemberCommandRequestEntity;
import com.maesungan.onprem.member.signup.entity.MemberCommandType;
import com.maesungan.onprem.member.signup.entity.MemberStatus;
import com.maesungan.onprem.member.signup.entity.SignupRequestStatus;
import com.maesungan.onprem.member.signup.repository.MemberCommandRequestRepository;
import com.maesungan.onprem.member.signup.repository.MemberRepository;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * AWS admin-service 가 발행한 회원 보안 명령(정지/해제)을 처리하고 결과 이벤트를 발행한다.
 *
 * <p>멱등성: {@code commandId} 를 {@link MemberCommandRequestEntity} 의 requestId 로 저장하여
 * 동일 commandId 재수신 시 원장을 재변경하지 않고 이전 결과를 재발행한다.</p>
 *
 * <p>실패 분리: 존재하지 않음/탈퇴 등 <b>결정적 거부</b>는 {@code COMMAND_REJECTED} 이벤트를 발행한다.
 * DB 타임아웃 같은 <b>일시적 실패</b>는 예외를 전파하여 Kafka 재시도에 맡긴다(결과 이벤트 미발행).</p>
 */
@Service
public class MemberSecurityService {

    static final String REASON_MEMBER_NOT_FOUND = ErrorCode.MEMBER_NOT_FOUND.getCode();
    static final String REASON_MEMBER_DELETED = "MEMBER_DELETED";

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final MemberRepository memberRepository;
    private final MemberCommandRequestRepository commandRequestRepository;
    private final MemberSecurityEventPublisher securityEventPublisher;

    public MemberSecurityService(
            MemberRepository memberRepository,
            MemberCommandRequestRepository commandRequestRepository,
            MemberSecurityEventPublisher securityEventPublisher
    ) {
        this.memberRepository = memberRepository;
        this.commandRequestRepository = commandRequestRepository;
        this.securityEventPublisher = securityEventPublisher;
    }

    @Transactional
    public void processCommand(MemberSecurityCommand command) {
        Optional<MemberCommandRequestEntity> existing =
                commandRequestRepository.findByRequestId(command.commandId());
        if (existing.isPresent()) {
            publishAfterCommit(rebuildEvent(existing.get(), command));
            return;
        }

        MemberCommandRequestEntity request = commandRequestRepository.save(
                MemberCommandRequestEntity.requested(command.commandId(), null, toCommandType(command.action()))
        );
        publishAfterCommit(applyCommand(command, request));
    }

    private MemberSecurityEvent applyCommand(MemberSecurityCommand command, MemberCommandRequestEntity request) {
        Optional<Member> memberOptional = memberRepository.findById(command.memberId());
        if (memberOptional.isEmpty()) {
            request.fail(REASON_MEMBER_NOT_FOUND);
            return rejectedEvent(command, null, REASON_MEMBER_NOT_FOUND);
        }

        Member member = memberOptional.get();
        if (member.getStatus() == MemberStatus.DELETED) {
            request.fail(REASON_MEMBER_DELETED);
            return rejectedEvent(command, member, REASON_MEMBER_DELETED);
        }

        switch (command.action()) {
            case SUSPEND -> member.suspendByAdmin();
            case RELEASE -> member.releaseLoginLock();
        }
        request.succeed(member);
        return resultEvent(command, member);
    }

    private MemberSecurityEvent rebuildEvent(MemberCommandRequestEntity request, MemberSecurityCommand command) {
        if (request.getStatus() == SignupRequestStatus.FAILED) {
            return rejectedEvent(command, request.getMember(), request.getReason());
        }
        return resultEvent(command, request.getMember());
    }

    private MemberSecurityEvent resultEvent(MemberSecurityCommand command, Member member) {
        MemberSecurityEventType eventType = command.action() == MemberSecurityAction.SUSPEND
                ? MemberSecurityEventType.ADMIN_SUSPENDED
                : MemberSecurityEventType.LOCK_RELEASED;
        return new MemberSecurityEvent(
                UUID.randomUUID().toString(),
                eventType,
                member.getId(),
                member.getLoginId(),
                toSecurityStatus(member.getStatus()),
                member.getLoginFailCount(),
                command.commandId(),
                null,
                OffsetDateTime.now(KST)
        );
    }

    private MemberSecurityEvent rejectedEvent(MemberSecurityCommand command, Member member, String reason) {
        return new MemberSecurityEvent(
                UUID.randomUUID().toString(),
                MemberSecurityEventType.COMMAND_REJECTED,
                command.memberId(),
                member == null ? null : member.getLoginId(),
                member == null ? null : toSecurityStatus(member.getStatus()),
                member == null ? 0 : member.getLoginFailCount(),
                command.commandId(),
                reason,
                OffsetDateTime.now(KST)
        );
    }

    private MemberSecurityStatus toSecurityStatus(MemberStatus status) {
        return switch (status) {
            case ACTIVE -> MemberSecurityStatus.ACTIVE;
            case SUSPENDED -> MemberSecurityStatus.SUSPENDED;
            case DELETED -> null;
        };
    }

    private MemberCommandType toCommandType(MemberSecurityAction action) {
        return action == MemberSecurityAction.SUSPEND
                ? MemberCommandType.ADMIN_SUSPEND
                : MemberCommandType.LOGIN_LOCK_RELEASE;
    }

    private void publishAfterCommit(MemberSecurityEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            securityEventPublisher.publish(event);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                securityEventPublisher.publish(event);
            }
        });
    }
}
