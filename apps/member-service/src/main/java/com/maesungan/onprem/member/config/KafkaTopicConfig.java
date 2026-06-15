package com.maesungan.onprem.member.config;

import com.maesungan.onprem.event.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * 회원 보안 토픽을 앱 기동 시 자동 생성한다(없을 때만).
 *
 * <p>{@code KafkaAdmin}(spring-kafka 자동구성)이 컨텍스트의 {@link NewTopic} 빈을 읽어
 * 브로커에 토픽을 보장한다. 회원 단위 순서는 메시지 key(memberId)로 보장되므로
 * 파티션이 여러 개여도 안전하다.</p>
 */
@Configuration
public class KafkaTopicConfig {

    private static final int PARTITIONS = 3;
    private static final short REPLICAS = 1;

    @Bean
    NewTopic memberSecurityEventTopic() {
        return TopicBuilder.name(KafkaTopics.MEMBER_SECURITY_EVENT)
                .partitions(PARTITIONS)
                .replicas(REPLICAS)
                .build();
    }

    @Bean
    NewTopic memberSecurityCommandTopic() {
        return TopicBuilder.name(KafkaTopics.MEMBER_SECURITY_COMMAND)
                .partitions(PARTITIONS)
                .replicas(REPLICAS)
                .build();
    }
}
