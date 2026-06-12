package com.maesungan.onprem.member.signup.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;

import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.member.MemberSignupResultEvent;
import com.maesungan.onprem.event.member.MemberSignupResultStatus;
import com.maesungan.onprem.member.signup.dto.MemberSignupRequest;
import com.maesungan.onprem.member.signup.dto.MemberSignupResponse;
import com.maesungan.onprem.member.signup.entity.Member;
import com.maesungan.onprem.member.signup.entity.MemberSignupRequestEntity;
import com.maesungan.onprem.member.signup.event.MemberSignupResultPublisher;
import com.maesungan.onprem.member.signup.repository.MemberRepository;
import com.maesungan.onprem.member.signup.repository.MemberSignupRequestRepository;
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
    private MemberSignupRequestRepository signupRequestRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private MemberSignupResultPublisher signupResultPublisher;

    private MemberSignupService memberSignupService;

    @BeforeEach
    void setUp() {
        memberSignupService = new MemberSignupService(
                memberRepository,
                signupRequestRepository,
                passwordEncoder,
                signupResultPublisher
        );
        CompletableFuture<SendResult<String, MemberSignupResultEvent>> publishResult =
                CompletableFuture.completedFuture(null);
        lenient().when(signupResultPublisher.publish(any(MemberSignupResultEvent.class)))
                .thenReturn(publishResult);
    }

    @Test
    void signupCreatesMemberAndPublishesSuccessEvent() {
        MemberSignupRequest request = request();
        given(signupRequestRepository.findByRequestId("req-1")).willReturn(Optional.empty());
        given(signupRequestRepository.save(any(MemberSignupRequestEntity.class)))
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

        MemberSignupResponse response = memberSignupService.signup(request);

        assertThat(response.status()).isEqualTo(MemberSignupResultStatus.SUCCESS);
        assertThat(response.memberId()).isEqualTo(100L);
        assertThat(response.reason()).isNull();

        ArgumentCaptor<Member> memberCaptor = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).save(memberCaptor.capture());
        assertThat(memberCaptor.getValue().getEmail()).isEqualTo("user@example.com");
        assertThat(memberCaptor.getValue().getPasswordHash()).isEqualTo("encoded-password");

        ArgumentCaptor<MemberSignupResultEvent> eventCaptor = ArgumentCaptor.forClass(MemberSignupResultEvent.class);
        verify(signupResultPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().status()).isEqualTo(MemberSignupResultStatus.SUCCESS);
        assertThat(eventCaptor.getValue().memberId()).isEqualTo(100L);
    }

    @Test
    void signupStoresFailedResultAndPublishesFailureEventWhenEmailDuplicated() {
        MemberSignupRequest request = request();
        given(signupRequestRepository.findByRequestId("req-1")).willReturn(Optional.empty());
        given(signupRequestRepository.save(any(MemberSignupRequestEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(memberRepository.existsByEmail("user@example.com")).willReturn(true);

        MemberSignupResponse response = memberSignupService.signup(request);

        assertThat(response.status()).isEqualTo(MemberSignupResultStatus.FAILED);
        assertThat(response.memberId()).isNull();
        assertThat(response.reason()).isEqualTo(ErrorCode.DUPLICATE_MEMBER_EMAIL.getCode());
        verify(memberRepository, never()).save(any(Member.class));

        ArgumentCaptor<MemberSignupResultEvent> eventCaptor = ArgumentCaptor.forClass(MemberSignupResultEvent.class);
        verify(signupResultPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().status()).isEqualTo(MemberSignupResultStatus.FAILED);
        assertThat(eventCaptor.getValue().reason()).isEqualTo(ErrorCode.DUPLICATE_MEMBER_EMAIL.getCode());
    }

    @Test
    void signupReturnsStoredResultWhenRequestIdAlreadyProcessed() {
        Member member = Member.create("user01", "user@example.com", "encoded-password", "nick", "01012345678");
        ReflectionTestUtils.setField(member, "id", 100L);
        MemberSignupRequestEntity signupRequest = MemberSignupRequestEntity.requested(
                "req-1",
                "user@example.com",
                "user01"
        );
        signupRequest.succeed(member);
        given(signupRequestRepository.findByRequestId("req-1")).willReturn(Optional.of(signupRequest));

        MemberSignupResponse response = memberSignupService.signup(request());

        assertThat(response.status()).isEqualTo(MemberSignupResultStatus.SUCCESS);
        assertThat(response.memberId()).isEqualTo(100L);
        verify(memberRepository, never()).save(any(Member.class));
        verify(signupResultPublisher, never()).publish(any(MemberSignupResultEvent.class));
    }

    private MemberSignupRequest request() {
        return new MemberSignupRequest(
                "req-1",
                "USER@example.com",
                "user01",
                "password123",
                "nick",
                "01012345678"
        );
    }
}
