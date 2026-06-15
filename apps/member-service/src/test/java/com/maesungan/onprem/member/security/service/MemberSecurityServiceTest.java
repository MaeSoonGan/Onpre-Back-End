package com.maesungan.onprem.member.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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
import com.maesungan.onprem.member.signup.repository.MemberCommandRequestRepository;
import com.maesungan.onprem.member.signup.repository.MemberRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MemberSecurityServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MemberCommandRequestRepository commandRequestRepository;

    @Mock
    private MemberSecurityEventPublisher securityEventPublisher;

    private MemberSecurityService memberSecurityService;

    @BeforeEach
    void setUp() {
        memberSecurityService = new MemberSecurityService(
                memberRepository,
                commandRequestRepository,
                securityEventPublisher
        );
        lenient().when(securityEventPublisher.publish(any(MemberSecurityEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void suspendSuspendsMemberKeepsCountAndPublishesAdminSuspendedEvent() {
        Member member = member(100L, MemberStatus.ACTIVE, 2);
        given(commandRequestRepository.findByRequestId("cmd-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findById(100L)).willReturn(Optional.of(member));

        memberSecurityService.processCommand(command("cmd-1", MemberSecurityAction.SUSPEND, 100L));

        assertThat(member.getStatus()).isEqualTo(MemberStatus.SUSPENDED);
        assertThat(member.getLoginFailCount()).isEqualTo(2);

        MemberSecurityEvent event = capturePublished();
        assertThat(event.eventType()).isEqualTo(MemberSecurityEventType.ADMIN_SUSPENDED);
        assertThat(event.status()).isEqualTo(MemberSecurityStatus.SUSPENDED);
        assertThat(event.commandId()).isEqualTo("cmd-1");
        assertThat(event.loginFailCount()).isEqualTo(2);
        assertThat(event.reason()).isNull();
    }

    @Test
    void releaseActivatesMemberResetsCountAndPublishesLockReleasedEvent() {
        Member member = member(100L, MemberStatus.SUSPENDED, 5);
        given(commandRequestRepository.findByRequestId("cmd-2")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findById(100L)).willReturn(Optional.of(member));

        memberSecurityService.processCommand(command("cmd-2", MemberSecurityAction.RELEASE, 100L));

        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(member.getLoginFailCount()).isZero();

        MemberSecurityEvent event = capturePublished();
        assertThat(event.eventType()).isEqualTo(MemberSecurityEventType.LOCK_RELEASED);
        assertThat(event.status()).isEqualTo(MemberSecurityStatus.ACTIVE);
        assertThat(event.loginFailCount()).isZero();
    }

    @Test
    void rejectsWhenMemberNotFound() {
        given(commandRequestRepository.findByRequestId("cmd-3")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findById(999L)).willReturn(Optional.empty());

        memberSecurityService.processCommand(command("cmd-3", MemberSecurityAction.RELEASE, 999L));

        MemberSecurityEvent event = capturePublished();
        assertThat(event.eventType()).isEqualTo(MemberSecurityEventType.COMMAND_REJECTED);
        assertThat(event.reason()).isEqualTo(MemberSecurityService.REASON_MEMBER_NOT_FOUND);
        assertThat(event.memberId()).isEqualTo(999L);
        assertThat(event.status()).isNull();
    }

    @Test
    void rejectsWhenMemberDeleted() {
        Member member = member(100L, MemberStatus.DELETED, 0);
        given(commandRequestRepository.findByRequestId("cmd-4")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findById(100L)).willReturn(Optional.of(member));

        memberSecurityService.processCommand(command("cmd-4", MemberSecurityAction.SUSPEND, 100L));

        assertThat(member.getStatus()).isEqualTo(MemberStatus.DELETED);
        MemberSecurityEvent event = capturePublished();
        assertThat(event.eventType()).isEqualTo(MemberSecurityEventType.COMMAND_REJECTED);
        assertThat(event.reason()).isEqualTo(MemberSecurityService.REASON_MEMBER_DELETED);
    }

    @Test
    void duplicateCommandIdRepublishesPriorResultWithoutChangingDb() {
        Member member = member(100L, MemberStatus.SUSPENDED, 3);
        MemberCommandRequestEntity processed = MemberCommandRequestEntity.requested(
                "cmd-5", null, MemberCommandType.ADMIN_SUSPEND);
        processed.succeed(member);
        given(commandRequestRepository.findByRequestId("cmd-5")).willReturn(Optional.of(processed));

        memberSecurityService.processCommand(command("cmd-5", MemberSecurityAction.SUSPEND, 100L));

        verify(memberRepository, never()).findById(any());
        verify(commandRequestRepository, never()).save(any(MemberCommandRequestEntity.class));

        MemberSecurityEvent event = capturePublished();
        assertThat(event.eventType()).isEqualTo(MemberSecurityEventType.ADMIN_SUSPENDED);
        assertThat(event.commandId()).isEqualTo("cmd-5");
        assertThat(event.status()).isEqualTo(MemberSecurityStatus.SUSPENDED);
    }

    private MemberSecurityEvent capturePublished() {
        ArgumentCaptor<MemberSecurityEvent> captor = ArgumentCaptor.forClass(MemberSecurityEvent.class);
        verify(securityEventPublisher).publish(captor.capture());
        return captor.getValue();
    }

    private MemberSecurityCommand command(String commandId, MemberSecurityAction action, Long memberId) {
        return new MemberSecurityCommand(
                commandId,
                action,
                memberId,
                "admin-01",
                "manual",
                OffsetDateTime.now(ZoneOffset.ofHours(9))
        );
    }

    private Member member(Long id, MemberStatus status, int loginFailCount) {
        Member member = Member.create("user01", "user@example.com", "encoded-password", "nick", "01012345678");
        ReflectionTestUtils.setField(member, "id", id);
        ReflectionTestUtils.setField(member, "status", status);
        ReflectionTestUtils.setField(member, "loginFailCount", loginFailCount);
        return member;
    }
}
