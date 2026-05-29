package com.maesungan.onprem.execution.config;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@EnableKafka
@Configuration
public class KafkaConsumerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerConfig.class);
    private static final long RETRY_INTERVAL_MILLIS = 1_000L;
    private static final long MAX_RETRY_ATTEMPTS = 2L;

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler(this::logFailure, new FixedBackOff(RETRY_INTERVAL_MILLIS, MAX_RETRY_ATTEMPTS));
    }

    private void logFailure(ConsumerRecord<?, ?> record, Exception exception) {
        log.error(
                "Failed to process Kafka record. topic={}, partition={}, offset={}, key={}",
                record.topic(),
                record.partition(),
                record.offset(),
                record.key(),
                exception
        );
    }
}
