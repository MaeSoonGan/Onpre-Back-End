package com.maesungan.onprem.member.signup.service;

import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.member.MemberCommandResultEvent;
import com.maesungan.onprem.event.member.MemberCommandResultStatus;
import com.maesungan.onprem.event.member.MemberCommandResultType;
import com.maesungan.onprem.event.member.MemberSecurityEvent;
import com.maesungan.onprem.event.member.MemberSecurityEventType;
import com.maesungan.onprem.event.member.MemberSecurityStatus;
import com.maesungan.onprem.member.security.event.MemberSecurityEventPublisher;
import com.maesungan.onprem.member.signup.dto.MemberCommandResponse;
import com.maesungan.onprem.member.signup.dto.MemberDeleteRequest;
import com.maesungan.onprem.member.signup.dto.MemberLoginIdFindRequest;
import com.maesungan.onprem.member.signup.dto.MemberLoginVerifyRequest;
import com.maesungan.onprem.member.signup.dto.MemberPasswordChangeRequest;
import com.maesungan.onprem.member.signup.dto.MemberPasswordResetRequest;
import com.maesungan.onprem.member.signup.dto.MemberSignupRequest;
import com.maesungan.onprem.member.signup.dto.MemberUpdateRequest;
import com.maesungan.onprem.member.signup.client.LedgerAccountClient;
import com.maesungan.onprem.member.signup.entity.Member;
import com.maesungan.onprem.member.signup.entity.MemberCommandRequestEntity;
import com.maesungan.onprem.member.signup.entity.MemberCommandType;
import com.maesungan.onprem.member.signup.entity.SignupRequestStatus;
import com.maesungan.onprem.member.signup.event.MemberCommandResultPublisher;
import com.maesungan.onprem.member.signup.repository.MemberCommandRequestRepository;
import com.maesungan.onprem.member.signup.repository.MemberRepository;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

@Service
public class MemberSignupService {

    private final MemberRepository memberRepository;
    private final MemberCommandRequestRepository commandRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final MemberCommandResultPublisher commandResultPublisher;
    private final LedgerAccountClient ledgerAccountClient;
    private final MemberSecurityEventPublisher securityEventPublisher;

    public MemberSignupService(
            MemberRepository memberRepository,
            MemberCommandRequestRepository commandRequestRepository,
            PasswordEncoder passwordEncoder,
            MemberCommandResultPublisher commandResultPublisher,
            LedgerAccountClient ledgerAccountClient,
            MemberSecurityEventPublisher securityEventPublisher
    ) {
        this.memberRepository = memberRepository;
        this.commandRequestRepository = commandRequestRepository;
        this.passwordEncoder = passwordEncoder;
        this.commandResultPublisher = commandResultPublisher;
        this.ledgerAccountClient = ledgerAccountClient;
        this.securityEventPublisher = securityEventPublisher;
    }

    @Transactional
    public MemberCommandResponse signup(MemberSignupRequest request) {
        SignupCommand command = SignupCommand.from(request);
        return processCommand(
                command.requestId(),
                command.requestHash(),
                MemberCommandType.SIGNUP,
                () -> handleSignup(command)
        );
    }

    @Transactional
    public MemberCommandResponse verifyLogin(MemberLoginVerifyRequest request) {
        LoginVerifyCommand command = LoginVerifyCommand.from(request);
        return processCommand(
                command.requestId(),
                command.requestHash(),
                MemberCommandType.LOGIN_VERIFY,
                () -> handleLoginVerify(command)
        );
    }

    @Transactional
    public MemberCommandResponse findLoginId(MemberLoginIdFindRequest request) {
        LoginIdFindCommand command = LoginIdFindCommand.from(request);
        return processCommand(
                command.requestId(),
                command.requestHash(),
                MemberCommandType.LOGIN_ID_FIND,
                () -> handleLoginIdFind(command)
        );
    }

    @Transactional
    public MemberCommandResponse changePassword(MemberPasswordChangeRequest request) {
        PasswordChangeCommand command = PasswordChangeCommand.from(request);
        return processCommand(
                command.requestId(),
                command.requestHash(),
                MemberCommandType.PASSWORD_CHANGE,
                () -> handlePasswordChange(command)
        );
    }

    @Transactional
    public MemberCommandResponse resetPassword(MemberPasswordResetRequest request) {
        PasswordResetCommand command = PasswordResetCommand.from(request);
        return processCommand(
                command.requestId(),
                command.requestHash(),
                MemberCommandType.PASSWORD_RESET,
                () -> handlePasswordReset(command)
        );
    }

    @Transactional
    public MemberCommandResponse deleteMember(MemberDeleteRequest request) {
        DeleteCommand command = DeleteCommand.from(request);
        return processCommand(
                command.requestId(),
                command.requestHash(),
                MemberCommandType.MEMBER_DELETE,
                () -> handleDelete(command)
        );
    }

    @Transactional
    public MemberCommandResponse updateMember(MemberUpdateRequest request) {
        UpdateCommand command = UpdateCommand.from(request);
        return processCommand(
                command.requestId(),
                command.requestHash(),
                MemberCommandType.MEMBER_UPDATE,
                () -> handleUpdate(command)
        );
    }

    private MemberCommandResponse processCommand(
            String requestId,
            String requestHash,
            MemberCommandType commandType,
            CommandHandler commandHandler
    ) {
        return commandRequestRepository.findByRequestId(requestId)
                .map(commandRequest -> toExistingCommandResponse(commandRequest, requestHash, commandType))
                .orElseGet(() -> processNewCommand(requestId, requestHash, commandType, commandHandler));
    }

    private MemberCommandResponse toExistingCommandResponse(
            MemberCommandRequestEntity commandRequest,
            String requestHash,
            MemberCommandType commandType
    ) {
        if (commandRequest.getRequestHash() != null && !commandRequest.getRequestHash().equals(requestHash)) {
            return new MemberCommandResponse(
                    commandRequest.getRequestId(),
                    commandType,
                    MemberCommandResultStatus.FAILED,
                    ErrorCode.REQUEST_ID_CONFLICT.getCode(),
                    LocalDateTime.now()
            );
        }
        return toResponse(commandRequest);
    }

    private MemberCommandResponse processNewCommand(
            String requestId,
            String requestHash,
            MemberCommandType commandType,
            CommandHandler commandHandler
    ) {
        MemberCommandRequestEntity commandRequest = commandRequestRepository.save(
                MemberCommandRequestEntity.requested(requestId, requestHash, commandType)
        );

        CommandResult result = commandHandler.handle();
        if (result.isSuccess()) {
            commandRequest.succeed(result.member());
            MemberCommandResponse response = toResponse(commandRequest);
            publishAfterCommit(toEvent(commandRequest, result.payload(), response.processedAt()));
            return response;
        } else {
            commandRequest.fail(result.reason());
            MemberCommandResponse response = toResponse(commandRequest);
            commandRequestRepository.delete(commandRequest);
            return response;
        }
    }

    private CommandResult handleSignup(SignupCommand command) {
        String duplicateReason = findDuplicateReason(command.email(), command.loginId(), command.phone(), null);
        if (duplicateReason != null) {
            return CommandResult.failed(duplicateReason, payload(
                    "email", command.email(),
                    "loginId", command.loginId(),
                    "nickname", command.nickname(),
                    "phone", command.phone()
            ));
        }

        Member member = memberRepository.save(Member.create(
                command.loginId(),
                command.email(),
                passwordEncoder.encode(command.password()),
                command.nickname(),
                command.phone()
        ));
        createBasicAccountAfterCommit(member.getId(), member.getLoginId());

        return CommandResult.success(member, memberPayload(member));
    }

    private CommandResult handleLoginVerify(LoginVerifyCommand command) {
        Optional<Member> memberOptional = StringUtils.hasText(command.loginId())
                ? memberRepository.findByLoginId(command.loginId())
                : memberRepository.findByEmail(command.email());

        if (memberOptional.isEmpty()) {
            return CommandResult.failed(ErrorCode.MEMBER_NOT_FOUND.getCode(), payload(
                    "loginId", command.loginId(),
                    "email", command.email()
            ));
        }

        Member member = memberOptional.get();
        if (!member.isActive()) {
            return CommandResult.failed(ErrorCode.INACTIVE_MEMBER.getCode(), memberIdentityPayload(member));
        }
        if (!passwordEncoder.matches(command.password(), member.getPasswordHash())) {
            boolean suspended = member.recordLoginFailure();
            if (suspended) {
                publishSecurityEventAfterCommit(autoSuspendEvent(member));
            }
            String reason = suspended
                    ? ErrorCode.MEMBER_SUSPENDED.getCode()
                    : ErrorCode.INVALID_MEMBER_PASSWORD.getCode();
            return CommandResult.failed(reason, memberIdentityPayload(member,
                    "loginFailCount", member.getLoginFailCount()));
        }

        member.resetLoginFailCount();
        return CommandResult.success(member, memberPayload(member));
    }

    private CommandResult handleLoginIdFind(LoginIdFindCommand command) {
        Optional<Member> memberOptional = memberRepository.findByEmail(command.email())
                .filter(member -> command.phone().equals(member.getPhone()));

        if (memberOptional.isEmpty()) {
            return CommandResult.failed(ErrorCode.MEMBER_NOT_FOUND.getCode(), payload(
                    "email", command.email(),
                    "phone", command.phone()
            ));
        }

        Member member = memberOptional.get();
        if (!member.isActive()) {
            return CommandResult.failed(ErrorCode.INACTIVE_MEMBER.getCode(), memberIdentityPayload(member));
        }

        return CommandResult.success(member, memberPayload(member));
    }

    private CommandResult handlePasswordChange(PasswordChangeCommand command) {
        Optional<Member> memberOptional = memberRepository.findById(command.memberId());
        if (memberOptional.isEmpty()) {
            return CommandResult.failed(ErrorCode.MEMBER_NOT_FOUND.getCode(), payload("memberId", command.memberId()));
        }

        Member member = memberOptional.get();
        String failureReason = validateActiveMemberAndPassword(member, command.currentPassword());
        if (failureReason != null) {
            return CommandResult.failed(failureReason, memberIdentityPayload(member));
        }

        member.changePassword(passwordEncoder.encode(command.newPassword()));
        return CommandResult.success(member, memberIdentityPayload(member));
    }

    private CommandResult handlePasswordReset(PasswordResetCommand command) {
        Optional<Member> memberOptional = memberRepository.findByEmail(command.email());
        if (memberOptional.isEmpty()) {
            return CommandResult.failed(ErrorCode.MEMBER_NOT_FOUND.getCode(), payload("email", command.email()));
        }

        Member member = memberOptional.get();
        if (!member.isActive()) {
            return CommandResult.failed(ErrorCode.INACTIVE_MEMBER.getCode(), memberIdentityPayload(member));
        }

        member.changePassword(passwordEncoder.encode(command.newPassword()));
        return CommandResult.success(member, memberIdentityPayload(member));
    }

    private CommandResult handleDelete(DeleteCommand command) {
        Optional<Member> memberOptional = memberRepository.findById(command.memberId());
        if (memberOptional.isEmpty()) {
            return CommandResult.failed(ErrorCode.MEMBER_NOT_FOUND.getCode(), payload("memberId", command.memberId()));
        }

        Member member = memberOptional.get();
        String failureReason = validateActiveMemberAndPassword(member, command.password());
        if (failureReason != null) {
            return CommandResult.failed(failureReason, memberIdentityPayload(member));
        }

        member.delete();
        return CommandResult.success(member, memberIdentityPayload(member, "status", member.getStatus().name()));
    }

    private CommandResult handleUpdate(UpdateCommand command) {
        Optional<Member> memberOptional = memberRepository.findById(command.memberId());
        if (memberOptional.isEmpty()) {
            return CommandResult.failed(ErrorCode.MEMBER_NOT_FOUND.getCode(), payload("memberId", command.memberId()));
        }

        Member member = memberOptional.get();
        if (!member.isActive()) {
            return CommandResult.failed(ErrorCode.INACTIVE_MEMBER.getCode(), memberIdentityPayload(member));
        }
        if (!StringUtils.hasText(command.nickname()) && !StringUtils.hasText(command.phone())) {
            return CommandResult.failed(ErrorCode.INVALID_MEMBER_UPDATE.getCode(), memberIdentityPayload(member));
        }
        if (StringUtils.hasText(command.phone()) && memberRepository.existsByPhoneAndIdNot(command.phone(), member.getId())) {
            return CommandResult.failed(ErrorCode.DUPLICATE_MEMBER_PHONE.getCode(), memberIdentityPayload(member, "phone", command.phone()));
        }

        member.updateProfile(blankToNull(command.nickname()), blankToNull(command.phone()));
        return CommandResult.success(member, memberPayload(member));
    }

    private String validateActiveMemberAndPassword(Member member, String rawPassword) {
        if (!member.isActive()) {
            return ErrorCode.INACTIVE_MEMBER.getCode();
        }
        if (!passwordEncoder.matches(rawPassword, member.getPasswordHash())) {
            return ErrorCode.INVALID_MEMBER_PASSWORD.getCode();
        }
        return null;
    }

    private String findDuplicateReason(String email, String loginId, String phone, Long currentMemberId) {
        if (memberRepository.existsByEmail(email)) {
            return ErrorCode.DUPLICATE_MEMBER_EMAIL.getCode();
        }
        if (memberRepository.existsByLoginId(loginId)) {
            return ErrorCode.DUPLICATE_MEMBER_LOGIN_ID.getCode();
        }
        if (currentMemberId == null && memberRepository.existsByPhone(phone)) {
            return ErrorCode.DUPLICATE_MEMBER_PHONE.getCode();
        }
        if (currentMemberId != null && memberRepository.existsByPhoneAndIdNot(phone, currentMemberId)) {
            return ErrorCode.DUPLICATE_MEMBER_PHONE.getCode();
        }
        return null;
    }

    private MemberCommandResponse toResponse(MemberCommandRequestEntity commandRequest) {
        return new MemberCommandResponse(
                commandRequest.getRequestId(),
                commandRequest.getCommandType(),
                toResultStatus(commandRequest.getStatus()),
                commandRequest.getReason(),
                processedAt(commandRequest)
        );
    }

    private MemberCommandResultStatus toResultStatus(SignupRequestStatus status) {
        return status == SignupRequestStatus.SUCCESS
                ? MemberCommandResultStatus.SUCCESS
                : MemberCommandResultStatus.FAILED;
    }

    private LocalDateTime processedAt(MemberCommandRequestEntity commandRequest) {
        return commandRequest.getUpdatedAt() == null ? LocalDateTime.now() : commandRequest.getUpdatedAt();
    }

    private MemberCommandResultEvent toEvent(
            MemberCommandRequestEntity commandRequest,
            Map<String, Object> payload,
            LocalDateTime processedAt
    ) {
        Member member = commandRequest.getMember();
        return new MemberCommandResultEvent(
                toEventType(commandRequest.getCommandType()),
                commandRequest.getRequestId(),
                member == null ? null : member.getId(),
                toResultStatus(commandRequest.getStatus()),
                commandRequest.getReason(),
                payload,
                processedAt
        );
    }

    private MemberCommandResultType toEventType(MemberCommandType commandType) {
        return switch (commandType) {
            case SIGNUP -> MemberCommandResultType.SIGNUP_RESULT;
            case LOGIN_VERIFY -> MemberCommandResultType.LOGIN_VERIFY_RESULT;
            case LOGIN_ID_FIND -> MemberCommandResultType.LOGIN_ID_FIND_RESULT;
            case PASSWORD_CHANGE -> MemberCommandResultType.PASSWORD_CHANGE_RESULT;
            case PASSWORD_RESET -> MemberCommandResultType.PASSWORD_RESET_RESULT;
            case MEMBER_DELETE -> MemberCommandResultType.MEMBER_DELETE_RESULT;
            case MEMBER_UPDATE -> MemberCommandResultType.MEMBER_UPDATE_RESULT;
            case ADMIN_SUSPEND, LOGIN_LOCK_RELEASE ->
                    throw new IllegalStateException("Security command type does not publish a member command result event: " + commandType);
        };
    }

    private void publishAfterCommit(MemberCommandResultEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            commandResultPublisher.publish(event);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                commandResultPublisher.publish(event);
            }
        });
    }

    private MemberSecurityEvent autoSuspendEvent(Member member) {
        return new MemberSecurityEvent(
                UUID.randomUUID().toString(),
                MemberSecurityEventType.LOGIN_AUTO_SUSPENDED,
                member.getId(),
                member.getLoginId(),
                MemberSecurityStatus.SUSPENDED,
                member.getLoginFailCount(),
                null,
                ErrorCode.MEMBER_SUSPENDED.getCode(),
                OffsetDateTime.now(ZoneId.of("Asia/Seoul"))
        );
    }

    private void publishSecurityEventAfterCommit(MemberSecurityEvent event) {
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

    private void createBasicAccountAfterCommit(Long memberId, String userId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            ledgerAccountClient.createBasicAccount(memberId, userId);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ledgerAccountClient.createBasicAccount(memberId, userId);
            }
        });
    }

    private Map<String, Object> memberPayload(Member member) {
        return memberIdentityPayload(
                member,
                "nickname", member.getNickname(),
                "phone", member.getPhone(),
                "status", member.getStatus().name()
        );
    }

    private Map<String, Object> memberIdentityPayload(Member member, Object... extraKeyValues) {
        Map<String, Object> payload = payload(
                "email", member.getEmail(),
                "loginId", member.getLoginId()
        );
        putPairs(payload, extraKeyValues);
        return payload;
    }

    private Map<String, Object> payload(Object... keyValues) {
        Map<String, Object> payload = new LinkedHashMap<>();
        putPairs(payload, keyValues);
        return payload;
    }

    private void putPairs(Map<String, Object> payload, Object... keyValues) {
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            Object value = keyValues[i + 1];
            if (value != null) {
                payload.put((String) keyValues[i], value);
            }
        }
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private interface CommandHandler {
        CommandResult handle();
    }

    private record CommandResult(
            Member member,
            String reason,
            Map<String, Object> payload
    ) {

        private static CommandResult success(Member member, Map<String, Object> payload) {
            return new CommandResult(member, null, payload);
        }

        private static CommandResult failed(String reason, Map<String, Object> payload) {
            return new CommandResult(null, reason, payload);
        }

        private boolean isSuccess() {
            return reason == null;
        }
    }

    private static String requestHash(Object... values) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Object value : values) {
                digest.update(String.valueOf(value).getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record SignupCommand(
            String requestId,
            String email,
            String loginId,
            String password,
            String nickname,
            String phone
    ) {

        private String requestHash() {
            return MemberSignupService.requestHash(
                    MemberCommandType.SIGNUP,
                    requestId,
                    email,
                    loginId,
                    password,
                    nickname,
                    phone
            );
        }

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

    private record LoginVerifyCommand(String requestId, String loginId, String email, String password) {

        private String requestHash() {
            return MemberSignupService.requestHash(
                    MemberCommandType.LOGIN_VERIFY,
                    requestId,
                    loginId,
                    email,
                    password
            );
        }

        private static LoginVerifyCommand from(MemberLoginVerifyRequest request) {
            return new LoginVerifyCommand(
                    request.requestId().trim(),
                    blankToNullStatic(request.loginId()),
                    blankToNullStatic(request.email()) == null ? null : request.email().trim().toLowerCase(Locale.ROOT),
                    request.password()
            );
        }
    }

    private record LoginIdFindCommand(String requestId, String email, String phone) {

        private String requestHash() {
            return MemberSignupService.requestHash(
                    MemberCommandType.LOGIN_ID_FIND,
                    requestId,
                    email,
                    phone
            );
        }

        private static LoginIdFindCommand from(MemberLoginIdFindRequest request) {
            return new LoginIdFindCommand(
                    request.requestId().trim(),
                    request.email().trim().toLowerCase(Locale.ROOT),
                    request.phone().trim()
            );
        }
    }

    private record PasswordChangeCommand(String requestId, Long memberId, String currentPassword, String newPassword) {

        private String requestHash() {
            return MemberSignupService.requestHash(
                    MemberCommandType.PASSWORD_CHANGE,
                    requestId,
                    memberId,
                    currentPassword,
                    newPassword
            );
        }

        private static PasswordChangeCommand from(MemberPasswordChangeRequest request) {
            return new PasswordChangeCommand(
                    request.requestId().trim(),
                    request.memberId(),
                    request.currentPassword(),
                    request.newPassword()
            );
        }
    }

    private record PasswordResetCommand(String requestId, String email, String newPassword) {

        private String requestHash() {
            return MemberSignupService.requestHash(
                    MemberCommandType.PASSWORD_RESET,
                    requestId,
                    email,
                    newPassword
            );
        }

        private static PasswordResetCommand from(MemberPasswordResetRequest request) {
            return new PasswordResetCommand(
                    request.requestId().trim(),
                    request.email().trim().toLowerCase(Locale.ROOT),
                    request.newPassword()
            );
        }
    }

    private record DeleteCommand(String requestId, Long memberId, String password) {

        private String requestHash() {
            return MemberSignupService.requestHash(
                    MemberCommandType.MEMBER_DELETE,
                    requestId,
                    memberId,
                    password
            );
        }

        private static DeleteCommand from(MemberDeleteRequest request) {
            return new DeleteCommand(
                    request.requestId().trim(),
                    request.memberId(),
                    request.password()
            );
        }
    }

    private record UpdateCommand(String requestId, Long memberId, String nickname, String phone) {

        private String requestHash() {
            return MemberSignupService.requestHash(
                    MemberCommandType.MEMBER_UPDATE,
                    requestId,
                    memberId,
                    nickname,
                    phone
            );
        }

        private static UpdateCommand from(MemberUpdateRequest request) {
            return new UpdateCommand(
                    request.requestId().trim(),
                    request.memberId(),
                    blankToNullStatic(request.nickname()),
                    blankToNullStatic(request.phone())
            );
        }
    }

    private static String blankToNullStatic(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
