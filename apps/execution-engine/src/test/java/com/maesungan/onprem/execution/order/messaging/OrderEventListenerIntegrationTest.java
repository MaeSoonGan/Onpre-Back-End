package com.maesungan.onprem.execution.order.messaging;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.order.ModifyType;
import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.event.order.OrderType;
import com.maesungan.onprem.event.order.PriceType;
import com.maesungan.onprem.execution.config.KafkaConsumerConfig;
import com.maesungan.onprem.execution.order.service.OrderEventProcessingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@EmbeddedKafka(
        partitions = 1,
        topics = {
                KafkaTopics.ORDER_REQUEST,
                KafkaTopics.ORDER_MODIFY,
                KafkaTopics.ORDER_CANCEL
        },
        bootstrapServersProperty = "spring.kafka.bootstrap-servers"
)
@SpringBootTest(
        classes = OrderEventListenerIntegrationTest.TestApplication.class,
        properties = {
                "spring.kafka.listener.auto-startup=true",
                "spring.kafka.consumer.group-id=execution-engine-order-listener-integration-test",
                "spring.kafka.consumer.auto-offset-reset=earliest",
                "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
                "spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.StringSerializer",
                "spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer",
                "spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer",
                "spring.kafka.consumer.properties.spring.json.trusted.packages=com.maesungan.onprem.event.*",
                "spring.kafka.consumer.properties.spring.json.use.type.headers=false",
                "logging.level.kafka=WARN",
                "logging.level.org.apache.kafka=WARN",
                "logging.level.org.springframework.kafka=WARN"
        }
)
class OrderEventListenerIntegrationTest {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @MockBean
    private OrderEventProcessingService orderEventProcessingService;

    @Test
    void orderRequestMessageIsConsumedFromKafka() throws Exception {
        String message = """
                {
                  "orderId": 5001,
                  "accountId": 1001,
                  "stockCode": "005930",
                  "stockName": "삼성전자",
                  "orderType": "BUY",
                  "priceType": "LIMIT",
                  "orderPrice": 72000,
                  "orderQuantity": 10,
                  "requestedAt": "2026-05-28T10:15:30"
                }
                """;

        kafkaTemplate.send(KafkaTopics.ORDER_REQUEST, "5001", message).get(5, TimeUnit.SECONDS);

        verify(orderEventProcessingService, timeout(5_000)).processOrderRequest(new OrderRequestEvent(
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        ));
    }

    @Test
    void orderModifyMessageIsConsumedFromKafka() throws Exception {
        String message = """
                {
                  "orderId": 5001,
                  "accountId": 1001,
                  "modifyType": "PRICE",
                  "newPrice": 71500,
                  "newQuantity": null,
                  "requestedAt": "2026-05-28T10:20:00"
                }
                """;

        kafkaTemplate.send(KafkaTopics.ORDER_MODIFY, "5001", message).get(5, TimeUnit.SECONDS);

        verify(orderEventProcessingService, timeout(5_000)).processOrderModify(new OrderModifyEvent(
                5001L,
                1001L,
                ModifyType.PRICE,
                71500L,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 20, 0)
        ));
    }

    @Test
    void orderCancelMessageIsConsumedFromKafka() throws Exception {
        String message = """
                {
                  "orderId": 5001,
                  "accountId": 1001,
                  "requestedAt": "2026-05-28T10:25:00"
                }
                """;

        kafkaTemplate.send(KafkaTopics.ORDER_CANCEL, "5001", message).get(5, TimeUnit.SECONDS);

        verify(orderEventProcessingService, timeout(5_000)).processOrderCancel(new OrderCancelEvent(
                5001L,
                1001L,
                LocalDateTime.of(2026, 5, 28, 10, 25, 0)
        ));
    }

    @SpringBootApplication(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class
    })
    @Import({OrderEventListener.class, KafkaConsumerConfig.class})
    static class TestApplication {
    }
}
