package com.maesungan.onprem.member.security.messaging;

import com.maesungan.onprem.event.member.MemberSecurityCommand;
import com.maesungan.onprem.member.security.service.MemberSecurityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * AWS admin-service 가 발행하는 {@code member.security.command}(정지/해제) 명령을 수신한다.
 *
 * <p>일시적 실패는 예외를 전파하여 Kafka 재시도에 맡기고, 결정적 거부는
 * {@link MemberSecurityService} 가 {@code COMMAND_REJECTED} 이벤트로 회신한다.</p>
 */
@Component
public class MemberSecurityCommandListener {

    private static final Logger log = LoggerFactory.getLogger(MemberSecurityCommandListener.class);

    private static final String COMMAND_VALUE_TYPE =
            "spring.json.value.default.type=com.maesungan.onprem.event.member.MemberSecurityCommand";
    private static final String TRUSTED_PACKAGES =
            "spring.json.trusted.packages=com.maesungan.onprem.event.*";
    private static final String USE_TYPE_HEADERS =
            "spring.json.use.type.headers=false";

    private final MemberSecurityService memberSecurityService;

    public MemberSecurityCommandListener(MemberSecurityService memberSecurityService) {
        this.memberSecurityService = memberSecurityService;
    }

    @KafkaListener(
            id = "member-security-command-listener",
            topics = "${member.security.command.topic:member.security.command}",
            groupId = "${member.security.command.consumer.group-id:onprem-member-security-command}",
            properties = {
                    COMMAND_VALUE_TYPE,
                    TRUSTED_PACKAGES,
                    USE_TYPE_HEADERS
            }
    )
    public void listen(@Payload MemberSecurityCommand command) {
        try {
            log.info(
                    "Received member security command. commandId={}, action={}, memberId={}, operator={}",
                    command == null ? null : command.commandId(),
                    command == null ? null : command.action(),
                    command == null ? null : command.memberId(),
                    command == null ? null : command.operator()
            );
            memberSecurityService.processCommand(command);
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to process member security command. commandId={}, action={}, memberId={}",
                    command == null ? null : command.commandId(),
                    command == null ? null : command.action(),
                    command == null ? null : command.memberId(),
                    exception
            );
            throw exception;
        }
    }
}
