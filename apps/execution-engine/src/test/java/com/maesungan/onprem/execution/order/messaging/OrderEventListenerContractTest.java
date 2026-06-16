package com.maesungan.onprem.execution.order.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.annotation.KafkaListener;

class OrderEventListenerContractTest {

    @Test
    void orderRequestListenerUsesOnPremKafkaContract() throws NoSuchMethodException {
        KafkaListener listener = listener("listenOrderRequest", OrderRequestEvent.class);

        assertThat(listener.topics()).containsExactly(KafkaTopics.ORDER_REQUEST);
        assertThat(listener.groupId()).isEqualTo("${spring.kafka.consumer.group-id}");
        assertThat(listener.properties()).containsExactly(
                "spring.json.value.default.type=com.maesungan.onprem.event.order.OrderRequestEvent"
        );
    }

    @Test
    void orderModifyListenerUsesOnPremKafkaContract() throws NoSuchMethodException {
        KafkaListener listener = listener("listenOrderModify", OrderModifyEvent.class);

        assertThat(listener.topics()).containsExactly(KafkaTopics.ORDER_MODIFY);
        assertThat(listener.groupId()).isEqualTo("${spring.kafka.consumer.group-id}");
        assertThat(listener.properties()).containsExactly(
                "spring.json.value.default.type=com.maesungan.onprem.event.order.OrderModifyEvent"
        );
    }

    @Test
    void orderCancelListenerUsesOnPremKafkaContract() throws NoSuchMethodException {
        KafkaListener listener = listener("listenOrderCancel", OrderCancelEvent.class);

        assertThat(listener.topics()).containsExactly(KafkaTopics.ORDER_CANCEL);
        assertThat(listener.groupId()).isEqualTo("${spring.kafka.consumer.group-id}");
        assertThat(listener.properties()).containsExactly(
                "spring.json.value.default.type=com.maesungan.onprem.event.order.OrderCancelEvent"
        );
    }

    private KafkaListener listener(String methodName, Class<?> payloadType) throws NoSuchMethodException {
        Method method = OrderEventListener.class.getDeclaredMethod(methodName, payloadType);
        return method.getAnnotation(KafkaListener.class);
    }
}
