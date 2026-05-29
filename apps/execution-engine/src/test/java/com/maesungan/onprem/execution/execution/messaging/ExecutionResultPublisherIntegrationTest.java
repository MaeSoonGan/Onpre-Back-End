package com.maesungan.onprem.execution.execution.messaging;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import com.maesungan.onprem.event.order.OrderStatus;
import com.maesungan.onprem.event.order.OrderType;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@EmbeddedKafka(
        partitions = 1,
        topics = KafkaTopics.EXECUTION_RESULT,
        bootstrapServersProperty = "spring.kafka.bootstrap-servers"
)
@SpringBootTest(
        classes = ExecutionResultPublisherIntegrationTest.TestApplication.class,
        properties = {
                "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
                "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer",
                "spring.kafka.producer.properties.spring.json.add.type.headers=false",
                "logging.level.kafka=WARN",
                "logging.level.org.apache.kafka=WARN",
                "logging.level.org.springframework.kafka=WARN"
        }
)
class ExecutionResultPublisherIntegrationTest {

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    private ExecutionResultPublisher executionResultPublisher;

    @Test
    void executionResultEventIsPublishedToKafka() throws Exception {
        Map<String, Object> consumerProperties = KafkaTestUtils.consumerProps(
                "execution-result-publisher-integration-test",
                "true",
                embeddedKafkaBroker
        );
        consumerProperties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProperties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        try (Consumer<String, String> consumer =
                     new DefaultKafkaConsumerFactory<String, String>(consumerProperties).createConsumer()) {
            embeddedKafkaBroker.consumeFromAnEmbeddedTopic(consumer, KafkaTopics.EXECUTION_RESULT);

            executionResultPublisher.publish(executionResultEvent()).get(5, TimeUnit.SECONDS);

            ConsumerRecord<String, String> record = KafkaTestUtils.getSingleRecord(
                    consumer,
                    KafkaTopics.EXECUTION_RESULT,
                    Duration.ofSeconds(5)
            );

            assertThat(record.key()).isEqualTo("5001");
            assertThat(record.value()).contains(
                    "\"executionId\":8001",
                    "\"orderId\":5001",
                    "\"accountId\":1001",
                    "\"stockCode\":\"005930\"",
                    "\"orderType\":\"BUY\"",
                    "\"orderStatus\":\"PARTIAL_FILLED\""
            );
        }
    }

    private ExecutionResultEvent executionResultEvent() {
        return new ExecutionResultEvent(
                8001L,
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                72000L,
                6L,
                432000L,
                4L,
                OrderStatus.PARTIAL_FILLED,
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );
    }

    @SpringBootApplication(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class
    })
    @Import(ExecutionResultPublisher.class)
    static class TestApplication {
    }
}
