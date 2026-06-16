package com.maesungan.onprem.execution.order.messaging;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.execution.order.service.OrderEventProcessingService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class OrderEventListener {

    private static final String ORDER_REQUEST_VALUE_TYPE =
            "spring.json.value.default.type=com.maesungan.onprem.event.order.OrderRequestEvent";
    private static final String ORDER_MODIFY_VALUE_TYPE =
            "spring.json.value.default.type=com.maesungan.onprem.event.order.OrderModifyEvent";
    private static final String ORDER_CANCEL_VALUE_TYPE =
            "spring.json.value.default.type=com.maesungan.onprem.event.order.OrderCancelEvent";

    private final OrderEventProcessingService orderEventProcessingService;

    public OrderEventListener(OrderEventProcessingService orderEventProcessingService) {
        this.orderEventProcessingService = orderEventProcessingService;
    }

    @KafkaListener(
            id = "execution-engine-order-request-listener",
            topics = KafkaTopics.ORDER_REQUEST,
            groupId = "${spring.kafka.consumer.group-id}",
            properties = ORDER_REQUEST_VALUE_TYPE
    )
    public void listenOrderRequest(@Payload OrderRequestEvent event) {
        orderEventProcessingService.processOrderRequest(event);
    }

    @KafkaListener(
            id = "execution-engine-order-modify-listener",
            topics = KafkaTopics.ORDER_MODIFY,
            groupId = "${spring.kafka.consumer.group-id}",
            properties = ORDER_MODIFY_VALUE_TYPE
    )
    public void listenOrderModify(@Payload OrderModifyEvent event) {
        orderEventProcessingService.processOrderModify(event);
    }

    @KafkaListener(
            id = "execution-engine-order-cancel-listener",
            topics = KafkaTopics.ORDER_CANCEL,
            groupId = "${spring.kafka.consumer.group-id}",
            properties = ORDER_CANCEL_VALUE_TYPE
    )
    public void listenOrderCancel(@Payload OrderCancelEvent event) {
        orderEventProcessingService.processOrderCancel(event);
    }
}
