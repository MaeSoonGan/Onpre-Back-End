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
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfSystemProperty(named = "execution.real-infra-test", matches = "true")
@SpringBootTest(classes = ExecutionEngineApplication.class, properties = {
        "spring.kafka.listener.auto-startup=true",
        "spring.kafka.consumer.group-id=execution-engine-real-infra-test-${random.uuid}",
        "spring.kafka.consumer.auto-offset-reset=latest",
        "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
        "spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.StringSerializer",
        "logging.level.kafka=WARN",
        "logging.level.org.apache.kafka=WARN",
        "logging.level.org.springframework.kafka=WARN"
})
class OrderEventRealInfrastructureTest {

    private static final Set<String> REQUIRED_TOPICS = Set.of(
            KafkaTopics.ORDER_REQUEST,
            KafkaTopics.ORDER_MODIFY,
            KafkaTopics.ORDER_CANCEL,
            KafkaTopics.EXECUTION_RESULT
    );

    @Autowired
    private Environment environment;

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

    private Long testOrderId;

    @AfterEach
    void cleanUp() {
        if (testOrderId != null) {
            orderRepository.findById(testOrderId).ifPresent(orderRepository::delete);
        }
    }

    @Test
    void orderRequestModifyAndCancelAreConsumedThroughRealKafkaAndPersistedToRealDatabase() throws Exception {
        ensureTopics();
        waitForListenersToJoinGroup();

        AccountReferenceEntity account = accountReferenceRepository.findAll(PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No account data found for real infrastructure test."));
        StockReferenceEntity stock = stockReferenceRepository.findAll(PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No stock data found for real infrastructure test."));

        testOrderId = nextOrderId();
        LocalDateTime requestedAt = LocalDateTime.now().withNano(0);

        OrderRequestEvent requestEvent = new OrderRequestEvent(
                testOrderId,
                account.getAccountId(),
                stock.getStockCode(),
                "실인프라테스트",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                requestedAt
        );
        send(KafkaTopics.ORDER_REQUEST, testOrderId, requestEvent);

        OrderEntity acceptedOrder = awaitOrder(
                testOrderId,
                order -> order.getStatus() == OrderStatus.ACCEPTED && order.getRemainingQuantity().equals(10L)
        );
        assertThat(acceptedOrder.getAccountId()).isEqualTo(account.getAccountId());
        assertThat(acceptedOrder.getStockCode()).isEqualTo(stock.getStockCode());
        assertThat(acceptedOrder.getOrderPrice()).isEqualTo(72000L);

        OrderModifyEvent modifyEvent = new OrderModifyEvent(
                testOrderId,
                account.getAccountId(),
                ModifyType.PRICE,
                71500L,
                null,
                requestedAt.plusMinutes(1)
        );
        send(KafkaTopics.ORDER_MODIFY, testOrderId, modifyEvent);

        OrderEntity modifiedOrder = awaitOrder(
                testOrderId,
                order -> order.getOrderPrice().equals(71500L) && order.getStatus() == OrderStatus.ACCEPTED
        );
        assertThat(modifiedOrder.getRemainingQuantity()).isEqualTo(10L);

        OrderCancelEvent cancelEvent = new OrderCancelEvent(
                testOrderId,
                account.getAccountId(),
                requestedAt.plusMinutes(2)
        );
        send(KafkaTopics.ORDER_CANCEL, testOrderId, cancelEvent);

        OrderEntity canceledOrder = awaitOrder(
                testOrderId,
                order -> order.getStatus() == OrderStatus.CANCELED && order.getRemainingQuantity().equals(0L)
        );
        assertThat(canceledOrder.getCanceledQuantity()).isEqualTo(10L);
    }

    private void ensureTopics() throws Exception {
        String bootstrapServers = environment.getRequiredProperty("spring.kafka.bootstrap-servers");
        try (AdminClient adminClient = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        ))) {
            Set<String> existingTopics = adminClient.listTopics().names().get(10, TimeUnit.SECONDS);
            List<NewTopic> missingTopics = REQUIRED_TOPICS.stream()
                    .filter(topic -> !existingTopics.contains(topic))
                    .map(topic -> new NewTopic(topic, 1, (short) 1))
                    .toList();

            if (!missingTopics.isEmpty()) {
                adminClient.createTopics(missingTopics).all().get(10, TimeUnit.SECONDS);
            }
        }
    }

    private void waitForListenersToJoinGroup() throws InterruptedException {
        Thread.sleep(Duration.ofSeconds(3).toMillis());
    }

    private Long nextOrderId() {
        for (int attempt = 0; attempt < 10; attempt++) {
            long orderId = 9_000_000_000_000L + ThreadLocalRandom.current().nextLong(1_000_000_000L);
            if (!orderRepository.existsById(orderId)) {
                return orderId;
            }
        }
        throw new IllegalStateException("Failed to generate unique test order id.");
    }

    private void send(String topic, Long orderId, Object event) throws Exception {
        kafkaTemplate.send(topic, String.valueOf(orderId), objectMapper.writeValueAsString(event))
                .get(10, TimeUnit.SECONDS);
    }

    private OrderEntity awaitOrder(Long orderId, Predicate<OrderEntity> condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        OrderEntity latestOrder = null;

        while (System.nanoTime() < deadline) {
            latestOrder = orderRepository.findById(orderId).orElse(null);
            if (latestOrder != null && condition.test(latestOrder)) {
                return latestOrder;
            }
            Thread.sleep(500);
        }

        throw new AssertionError("Timed out waiting for order state. orderId=" + orderId
                + ", latestStatus=" + (latestOrder == null ? "null" : latestOrder.getStatus()));
    }
}
