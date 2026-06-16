package com.maesungan.onprem.member.security.event;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.member.MemberSecurityEvent;
import java.util.concurrent.CompletableFuture;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

/**
 * 회원 보안 상태 변화 이벤트를 {@code member.security.event} 토픽으로 발행한다.
 *
 * <p>회원 단위 순서 보장을 위해 Kafka 메시지 key 는 {@code memberId} 를 사용한다.</p>
 */
@Component
public class MemberSecurityEventPublisher {

    private final KafkaTemplate<String, MemberSecurityEvent> kafkaTemplate;

    public MemberSecurityEventPublisher(KafkaTemplate<String, MemberSecurityEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, MemberSecurityEvent>> publish(MemberSecurityEvent event) {
        return kafkaTemplate.send(KafkaTopics.MEMBER_SECURITY_EVENT, String.valueOf(event.memberId()), event);
    }
}
