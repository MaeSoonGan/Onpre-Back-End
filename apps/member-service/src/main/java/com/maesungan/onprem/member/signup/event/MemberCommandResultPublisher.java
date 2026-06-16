package com.maesungan.onprem.member.signup.event;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.member.MemberCommandResultEvent;
import java.util.concurrent.CompletableFuture;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class MemberCommandResultPublisher {

    private final KafkaTemplate<String, MemberCommandResultEvent> kafkaTemplate;

    public MemberCommandResultPublisher(KafkaTemplate<String, MemberCommandResultEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, MemberCommandResultEvent>> publish(MemberCommandResultEvent event) {
        return kafkaTemplate.send(KafkaTopics.MEMBER_COMMAND_RESULT, event.requestId(), event);
    }
}
