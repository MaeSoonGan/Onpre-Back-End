package com.maesungan.onprem.member.signup.event;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.member.MemberSignupResultEvent;
import java.util.concurrent.CompletableFuture;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class MemberSignupResultPublisher {

    private final KafkaTemplate<String, MemberSignupResultEvent> kafkaTemplate;

    public MemberSignupResultPublisher(KafkaTemplate<String, MemberSignupResultEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, MemberSignupResultEvent>> publish(MemberSignupResultEvent event) {
        return kafkaTemplate.send(KafkaTopics.MEMBER_SIGNUP_RESULT, event.requestId(), event);
    }
}
