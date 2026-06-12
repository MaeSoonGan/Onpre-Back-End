package com.maesungan.onprem.member.signup.service;

import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.member.MemberSignupResultEvent;
import com.maesungan.onprem.event.member.MemberSignupResultStatus;
import com.maesungan.onprem.member.signup.dto.MemberSignupRequest;
import com.maesungan.onprem.member.signup.dto.MemberSignupResponse;
import com.maesungan.onprem.member.signup.entity.Member;
import com.maesungan.onprem.member.signup.entity.MemberSignupRequestEntity;
import com.maesungan.onprem.member.signup.entity.SignupRequestStatus;
import com.maesungan.onprem.member.signup.event.MemberSignupResultPublisher;
import com.maesungan.onprem.member.signup.repository.MemberRepository;
import com.maesungan.onprem.member.signup.repository.MemberSignupRequestRepository;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class MemberSignupService {

    private final MemberRepository memberRepository;
    private final MemberSignupRequestRepository signupRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final MemberSignupResultPublisher signupResultPublisher;

    public MemberSignupService(
            MemberRepository memberRepository,
            MemberSignupRequestRepository signupRequestRepository,
            PasswordEncoder passwordEncoder,
            MemberSignupResultPublisher signupResultPublisher
    ) {
        this.memberRepository = memberRepository;
        this.signupRequestRepository = signupRequestRepository;
        this.passwordEncoder = passwordEncoder;
        this.signupResultPublisher = signupResultPublisher;
    }

    @Transactional
    public MemberSignupResponse signup(MemberSignupRequest request) {
        SignupCommand command = SignupCommand.from(request);

        return signupRequestRepository.findByRequestId(command.requestId())
                .map(this::toResponse)
                .orElseGet(() -> processNewSignup(command));
    }

    private MemberSignupResponse processNewSignup(SignupCommand command) {
        MemberSignupRequestEntity signupRequest = signupRequestRepository.save(
                MemberSignupRequestEntity.requested(command.requestId(), command.email(), command.loginId())
        );

        String duplicateReason = findDuplicateReason(command);
        if (duplicateReason != null) {
            signupRequest.fail(duplicateReason);
            MemberSignupResponse response = toResponse(signupRequest);
            publishAfterCommit(toEvent(response));
            return response;
        }

        Member member = memberRepository.save(Member.create(
                command.loginId(),
                command.email(),
                passwordEncoder.encode(command.password()),
                command.nickname(),
                command.phone()
        ));

        signupRequest.succeed(member);
        MemberSignupResponse response = toResponse(signupRequest);
        publishAfterCommit(toEvent(response));
        return response;
    }

    private String findDuplicateReason(SignupCommand command) {
        if (memberRepository.existsByEmail(command.email())) {
            return ErrorCode.DUPLICATE_MEMBER_EMAIL.getCode();
        }
        if (memberRepository.existsByLoginId(command.loginId())) {
            return ErrorCode.DUPLICATE_MEMBER_LOGIN_ID.getCode();
        }
        if (memberRepository.existsByPhone(command.phone())) {
            return ErrorCode.DUPLICATE_MEMBER_PHONE.getCode();
        }
        return null;
    }

    private MemberSignupResponse toResponse(MemberSignupRequestEntity signupRequest) {
        Member member = signupRequest.getMember();
        MemberSignupResultStatus resultStatus = toResultStatus(signupRequest.getStatus());
        return new MemberSignupResponse(
                signupRequest.getRequestId(),
                member == null ? null : member.getId(),
                signupRequest.getEmail(),
                signupRequest.getLoginId(),
                resultStatus,
                signupRequest.getFailureReason(),
                processedAt(signupRequest)
        );
    }

    private MemberSignupResultStatus toResultStatus(SignupRequestStatus status) {
        return status == SignupRequestStatus.SUCCESS
                ? MemberSignupResultStatus.SUCCESS
                : MemberSignupResultStatus.FAILED;
    }

    private LocalDateTime processedAt(MemberSignupRequestEntity signupRequest) {
        return signupRequest.getUpdatedAt() == null ? LocalDateTime.now() : signupRequest.getUpdatedAt();
    }

    private MemberSignupResultEvent toEvent(MemberSignupResponse response) {
        return new MemberSignupResultEvent(
                response.requestId(),
                response.memberId(),
                response.email(),
                response.loginId(),
                response.status(),
                response.reason(),
                response.processedAt()
        );
    }

    private void publishAfterCommit(MemberSignupResultEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            signupResultPublisher.publish(event);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                signupResultPublisher.publish(event);
            }
        });
    }

    private record SignupCommand(
            String requestId,
            String email,
            String loginId,
            String password,
            String nickname,
            String phone
    ) {

        private static SignupCommand from(MemberSignupRequest request) {
            return new SignupCommand(
                    request.requestId().trim(),
                    request.email().trim().toLowerCase(Locale.ROOT),
                    request.loginId().trim(),
                    request.password(),
                    request.nickname().trim(),
                    request.phone().trim()
            );
        }
    }
}
