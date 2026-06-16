package com.maesungan.onprem.member.signup.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.member.MemberCommandResultEvent;
import com.maesungan.onprem.event.member.MemberCommandResultStatus;
import com.maesungan.onprem.event.member.MemberCommandResultType;
import com.maesungan.onprem.event.member.MemberSecurityEvent;
import com.maesungan.onprem.event.member.MemberSecurityEventType;
import com.maesungan.onprem.member.security.event.MemberSecurityEventPublisher;
import com.maesungan.onprem.member.signup.dto.MemberCommandResponse;
import com.maesungan.onprem.member.signup.dto.MemberLoginVerifyRequest;
import com.maesungan.onprem.member.signup.dto.MemberSignupRequest;
import com.maesungan.onprem.member.signup.dto.MemberUpdateRequest;
import com.maesungan.onprem.member.signup.client.LedgerAccountClient;
import com.maesungan.onprem.member.signup.entity.Member;
import com.maesungan.onprem.member.signup.entity.MemberCommandRequestEntity;
import com.maesungan.onprem.member.signup.entity.MemberCommandType;
import com.maesungan.onprem.member.signup.entity.MemberStatus;
import com.maesungan.onprem.member.signup.event.MemberCommandResultPublisher;
import com.maesungan.onprem.member.signup.repository.MemberCommandRequestRepository;
import com.maesungan.onprem.member.signup.repository.MemberRepository;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.SendResult;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MemberSignupServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MemberCommandRequestRepository commandRequestRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private MemberCommandResultPublisher commandResultPublisher;

    @Mock
    private LedgerAccountClient ledgerAccountClient;

    @Mock
    private MemberSecurityEventPublisher securityEventPublisher;

    private MemberSignupService memberSignupService;

    @BeforeEach
    void setUp() {
        memberSignupService = new MemberSignupService(
                memberRepository,
                commandRequestRepository,
                passwordEncoder,
                commandResultPublisher,
                ledgerAccountClient,
                securityEventPublisher
        );
        CompletableFuture<SendResult<String, MemberCommandResultEvent>> publishResult =
                CompletableFuture.completedFuture(null);
        lenient().when(commandResultPublisher.publish(any(MemberCommandResultEvent.class)))
                .thenReturn(publishResult);
        lenient().when(securityEventPublisher.publish(any(MemberSecurityEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void signupCreatesMemberAndPublishesUnifiedSuccessEvent() {
        given(commandRequestRepository.findByRequestId("req-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.existsByEmail("user@example.com")).willReturn(false);
        given(memberRepository.existsByLoginId("user01")).willReturn(false);
        given(memberRepository.existsByPhone("01012345678")).willReturn(false);
        given(passwordEncoder.encode("password123")).willReturn("encoded-password");
        given(memberRepository.save(any(Member.class))).willAnswer(invocation -> {
            Member member = invocation.getArgument(0);
            ReflectionTestUtils.setField(member, "id", 100L);
            return member;
        });

        MemberCommandResponse response = memberSignupService.signup(signupRequest());

        assertThat(response.commandType()).isEqualTo(MemberCommandType.SIGNUP);
        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.SUCCESS);
        assertThat(response.reason()).isNull();

        ArgumentCaptor<Member> memberCaptor = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).save(memberCaptor.capture());
        assertThat(memberCaptor.getValue().getEmail()).isEqualTo("user@example.com");
        assertThat(memberCaptor.getValue().getPasswordHash()).isEqualTo("encoded-password");
        verify(ledgerAccountClient).createBasicAccount(100L, "user01");

        ArgumentCaptor<MemberCommandResultEvent> eventCaptor = ArgumentCaptor.forClass(MemberCommandResultEvent.class);
        verify(commandResultPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().eventType()).isEqualTo(MemberCommandResultType.SIGNUP_RESULT);
        assertThat(eventCaptor.getValue().status()).isEqualTo(MemberCommandResultStatus.SUCCESS);
        assertThat(eventCaptor.getValue().memberId()).isEqualTo(100L);
        assertThat(eventCaptor.getValue().payload()).containsEntry("email", "user@example.com");
    }

    @Test
    void signupDoesNotPublishEventWhenEmailDuplicated() {
        given(commandRequestRepository.findByRequestId("req-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.existsByEmail("user@example.com")).willReturn(true);

        MemberCommandResponse response = memberSignupService.signup(signupRequest());

        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.FAILED);
        assertThat(response.reason()).isEqualTo(ErrorCode.DUPLICATE_MEMBER_EMAIL.getCode());
        verify(memberRepository, never()).save(any(Member.class));
        verify(ledgerAccountClient, never()).createBasicAccount(any(), any());
        verify(commandRequestRepository).delete(any(MemberCommandRequestEntity.class));

        verify(commandResultPublisher, never()).publish(any(MemberCommandResultEvent.class));
    }

    @Test
    void loginVerifyPublishesSuccessEventWhenPasswordMatches() {
        Member member = member(100L, "user01", "user@example.com", "encoded-password", "nick", "01012345678");
        given(commandRequestRepository.findByRequestId("login-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findByLoginId("user01")).willReturn(Optional.of(member));
        given(passwordEncoder.matches("password123", "encoded-password")).willReturn(true);

        MemberCommandResponse response = memberSignupService.verifyLogin(
                new MemberLoginVerifyRequest("login-1", "user01", null, "password123")
        );

        assertThat(response.commandType()).isEqualTo(MemberCommandType.LOGIN_VERIFY);
        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.SUCCESS);

        ArgumentCaptor<MemberCommandResultEvent> eventCaptor = ArgumentCaptor.forClass(MemberCommandResultEvent.class);
        verify(commandResultPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().eventType()).isEqualTo(MemberCommandResultType.LOGIN_VERIFY_RESULT);
        assertThat(eventCaptor.getValue().payload()).containsEntry("loginId", "user01");
    }

    @Test
    void loginVerifyIncrementsFailedCountWhenPasswordDoesNotMatch() {
        Member member = member(100L, "user01", "user@example.com", "encoded-password", "nick", "01012345678");
        given(commandRequestRepository.findByRequestId("login-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findByLoginId("user01")).willReturn(Optional.of(member));
        given(passwordEncoder.matches("wrong-password", "encoded-password")).willReturn(false);

        MemberCommandResponse response = memberSignupService.verifyLogin(
                new MemberLoginVerifyRequest("login-1", "user01", null, "wrong-password")
        );

        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.FAILED);
        assertThat(response.reason()).isEqualTo(ErrorCode.INVALID_MEMBER_PASSWORD.getCode());
        assertThat(member.getLoginFailCount()).isEqualTo(1);
        assertThat(member.isActive()).isTrue();
        verify(commandResultPublisher, never()).publish(any(MemberCommandResultEvent.class));
        verify(securityEventPublisher, never()).publish(any(MemberSecurityEvent.class));
    }

    @Test
    void loginVerifySuspendsMemberAndPublishesAutoSuspendEventWhenFailedCountReachesThreshold() {
        Member member = member(100L, "user01", "user@example.com", "encoded-password", "nick", "01012345678");
        ReflectionTestUtils.setField(member, "loginFailCount", Member.MAX_FAILED_LOGIN_ATTEMPTS - 1);
        given(commandRequestRepository.findByRequestId("login-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findByLoginId("user01")).willReturn(Optional.of(member));
        given(passwordEncoder.matches("wrong-password", "encoded-password")).willReturn(false);

        MemberCommandResponse response = memberSignupService.verifyLogin(
                new MemberLoginVerifyRequest("login-1", "user01", null, "wrong-password")
        );

        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.FAILED);
        assertThat(response.reason()).isEqualTo(ErrorCode.MEMBER_SUSPENDED.getCode());
        assertThat(member.getLoginFailCount()).isEqualTo(Member.MAX_FAILED_LOGIN_ATTEMPTS);
        assertThat(member.getStatus()).isEqualTo(MemberStatus.SUSPENDED);
        assertThat(member.isActive()).isFalse();

        ArgumentCaptor<MemberSecurityEvent> eventCaptor = ArgumentCaptor.forClass(MemberSecurityEvent.class);
        verify(securityEventPublisher).publish(eventCaptor.capture());
        MemberSecurityEvent event = eventCaptor.getValue();
        assertThat(event.eventType()).isEqualTo(MemberSecurityEventType.LOGIN_AUTO_SUSPENDED);
        assertThat(event.memberId()).isEqualTo(100L);
        assertThat(event.loginFailCount()).isEqualTo(Member.MAX_FAILED_LOGIN_ATTEMPTS);
        assertThat(event.commandId()).isNull();
        assertThat(event.occurredAt()).isNotNull();
    }

    @Test
    void loginVerifyResetsFailedCountWhenPasswordMatches() {
        Member member = member(100L, "user01", "user@example.com", "encoded-password", "nick", "01012345678");
        ReflectionTestUtils.setField(member, "loginFailCount", 3);
        given(commandRequestRepository.findByRequestId("login-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findByLoginId("user01")).willReturn(Optional.of(member));
        given(passwordEncoder.matches("password123", "encoded-password")).willReturn(true);

        MemberCommandResponse response = memberSignupService.verifyLogin(
                new MemberLoginVerifyRequest("login-1", "user01", null, "password123")
        );

        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.SUCCESS);
        assertThat(member.getLoginFailCount()).isZero();
    }

    @Test
    void updateMemberDoesNotPublishEventWhenPhoneDuplicated() {
        Member member = member(100L, "user01", "user@example.com", "encoded-password", "nick", "01012345678");
        given(commandRequestRepository.findByRequestId("update-1")).willReturn(Optional.empty());
        given(commandRequestRepository.save(any(MemberCommandRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.findById(100L)).willReturn(Optional.of(member));
        given(memberRepository.existsByPhoneAndIdNot("01099999999", 100L)).willReturn(true);

        MemberCommandResponse response = memberSignupService.updateMember(
                new MemberUpdateRequest("update-1", 100L, "newNick", "01099999999")
        );

        assertThat(response.commandType()).isEqualTo(MemberCommandType.MEMBER_UPDATE);
        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.FAILED);
        assertThat(response.reason()).isEqualTo(ErrorCode.DUPLICATE_MEMBER_PHONE.getCode());
        verify(commandRequestRepository).delete(any(MemberCommandRequestEntity.class));

        verify(commandResultPublisher, never()).publish(any(MemberCommandResultEvent.class));
    }

    @Test
    void commandReturnsStoredResultWhenRequestIdAlreadyProcessed() {
        MemberCommandRequestEntity commandRequest = MemberCommandRequestEntity.requested(
                "req-1",
                null,
                MemberCommandType.SIGNUP
        );
        commandRequest.succeed(member(100L, "user01", "user@example.com", "encoded-password", "nick", "01012345678"));
        given(commandRequestRepository.findByRequestId("req-1")).willReturn(Optional.of(commandRequest));

        MemberCommandResponse response = memberSignupService.signup(signupRequest());

        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.SUCCESS);
        verify(memberRepository, never()).save(any(Member.class));
        verify(commandResultPublisher, never()).publish(any(MemberCommandResultEvent.class));
    }

    @Test
    void commandFailsWhenRequestIdAlreadyUsedWithDifferentBody() {
        MemberCommandRequestEntity commandRequest = MemberCommandRequestEntity.requested(
                "req-1",
                "different-request-hash",
                MemberCommandType.SIGNUP
        );
        commandRequest.succeed(member(100L, "user01", "user@example.com", "encoded-password", "nick", "01012345678"));
        given(commandRequestRepository.findByRequestId("req-1")).willReturn(Optional.of(commandRequest));

        MemberCommandResponse response = memberSignupService.signup(signupRequest());

        assertThat(response.status()).isEqualTo(MemberCommandResultStatus.FAILED);
        assertThat(response.reason()).isEqualTo(ErrorCode.REQUEST_ID_CONFLICT.getCode());
        verify(memberRepository, never()).save(any(Member.class));
        verify(commandResultPublisher, never()).publish(any(MemberCommandResultEvent.class));
    }

    private MemberSignupRequest signupRequest() {
        return new MemberSignupRequest(
                "req-1",
                "USER@example.com",
                "user01",
                "password123",
                "nick",
                "01012345678"
        );
    }

    private Member member(Long id, String loginId, String email, String passwordHash, String nickname, String phone) {
        Member member = Member.create(loginId, email, passwordHash, nickname, phone);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
