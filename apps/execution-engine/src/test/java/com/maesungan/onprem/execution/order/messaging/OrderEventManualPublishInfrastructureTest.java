package com.maesungan.onprem.execution.order.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.order.ModifyType;
import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.event.order.OrderType;
import com.maesungan.onprem.event.order.PriceType;
import com.maesungan.onprem.execution.ExecutionEngineApplication;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import com.maesungan.onprem.execution.reference.domain.AccountReferenceEntity;
import com.maesungan.onprem.execution.reference.domain.StockReferenceEntity;
import com.maesungan.onprem.execution.reference.repository.AccountReferenceRepository;
import com.maesungan.onprem.execution.reference.repository.StockReferenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfSystemProperty(named = "execution.manual-infra-test", matches = "true")
@SpringBootTest(classes = ExecutionEngineApplication.class, properties = {
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
        "spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.StringSerializer",
        "logging.level.kafka=WARN",
        "logging.level.org.apache.kafka=WARN",
        "logging.level.org.springframework.kafka=WARN"
})
class OrderEventManualPublishInfrastructureTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private AccountReferenceRepository accountReferenceRepository;

    @Autowired
    private StockReferenceRepository stockReferenceRepository;

    @Test
    void publishOrderEventsAndKeepOrderForManualDatabaseCheck() throws Exception {
        AccountReferenceEntity account = accountReferenceRepository.findAll(PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No account data found for manual infrastructure test."));
        StockReferenceEntity stock = stockReferenceRepository.findAll(PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No stock data found for manual infrastructure test."));

        Long orderId = manualOrderId();
        LocalDateTime requestedAt = LocalDateTime.now().withNano(0);

        send(KafkaTopics.ORDER_REQUEST, orderId, new OrderRequestEvent(
                orderId,
                account.getAccountId(),
                stock.getStockCode(),
                "실인프라확인",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                requestedAt
        ));

        OrderEntity acceptedOrder = awaitOrder(
                orderId,
                order -> order.getStatus() == OrderStatus.ACCEPTED && order.getRemainingQuantity().equals(10L)
        );
        assertThat(acceptedOrder.getOrderPrice()).isEqualTo(72000L);

        send(KafkaTopics.ORDER_MODIFY, orderId, new OrderModifyEvent(
                orderId,
                account.getAccountId(),
                ModifyType.PRICE,
                71500L,
                null,
                requestedAt.plusMinutes(1)
        ));

        OrderEntity modifiedOrder = awaitOrder(
                orderId,
                order -> order.getStatus() == OrderStatus.ACCEPTED && order.getOrderPrice().equals(71500L)
        );
        assertThat(modifiedOrder.getRemainingQuantity()).isEqualTo(10L);

        send(KafkaTopics.ORDER_CANCEL, orderId, new OrderCancelEvent(
                orderId,
                account.getAccountId(),
                requestedAt.plusMinutes(2)
        ));

        OrderEntity canceledOrder = awaitOrder(
                orderId,
                order -> order.getStatus() == OrderStatus.CANCELED && order.getRemainingQuantity().equals(0L)
        );
        assertThat(canceledOrder.getCanceledQuantity()).isEqualTo(10L);
    }

    private Long manualOrderId() {
        String configuredOrderId = System.getProperty("execution.manual-test-order-id");
        if (configuredOrderId != null && !configuredOrderId.isBlank()) {
            Long orderId = Long.valueOf(configuredOrderId);
            if (orderRepository.existsById(orderId)) {
                throw new IllegalStateException("Manual test order id already exists. orderId=" + orderId);
            }
            return orderId;
        }

        for (int attempt = 0; attempt < 10; attempt++) {
            long orderId = 9_100_000_000_000L + ThreadLocalRandom.current().nextLong(1_000_000_000L);
            if (!orderRepository.existsById(orderId)) {
                return orderId;
            }
        }
        throw new IllegalStateException("Failed to generate unique manual test order id.");
    }

    private void send(String topic, Long orderId, Object event) throws Exception {
        kafkaTemplate.send(topic, String.valueOf(orderId), objectMapper.writeValueAsString(event))
                .get(10, TimeUnit.SECONDS);
    }

    private OrderEntity awaitOrder(Long orderId, Predicate<OrderEntity> condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        OrderEntity latestOrder = null;

        while (System.nanoTime() < deadline) {
            latestOrder = orderRepository.findById(orderId).orElse(null);
            if (latestOrder != null && condition.test(latestOrder)) {
                return latestOrder;
            }
            Thread.sleep(500);
        }

        throw new AssertionError("Timed out waiting for manual order state. orderId=" + orderId
                + ", latestStatus=" + (latestOrder == null ? "null" : latestOrder.getStatus()));
    }
}
