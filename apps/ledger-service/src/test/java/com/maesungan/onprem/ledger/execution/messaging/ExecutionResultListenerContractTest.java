package com.maesungan.onprem.ledger.execution.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.annotation.KafkaListener;

class ExecutionResultListenerContractTest {

    @Test
    void executionResultListenerUsesOnPremKafkaContract() throws NoSuchMethodException {
        Method method = ExecutionResultListener.class.getDeclaredMethod("listenExecutionResult", ExecutionResultEvent.class);
        KafkaListener listener = method.getAnnotation(KafkaListener.class);

        assertThat(listener.topics()).containsExactly(KafkaTopics.EXECUTION_RESULT);
        assertThat(listener.groupId()).isEqualTo("${spring.kafka.consumer.group-id}");
        assertThat(listener.properties()).containsExactly(
                "spring.json.value.default.type=com.maesungan.onprem.event.execution.ExecutionResultEvent",
                "spring.json.trusted.packages=com.maesungan.onprem.event.*",
                "spring.json.use.type.headers=false"
        );
    }
}
