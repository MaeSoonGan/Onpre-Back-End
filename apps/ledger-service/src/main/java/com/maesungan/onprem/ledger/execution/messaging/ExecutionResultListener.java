package com.maesungan.onprem.ledger.execution.messaging;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import com.maesungan.onprem.ledger.execution.service.ExecutionResultLedgerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class ExecutionResultListener {

    private static final Logger log = LoggerFactory.getLogger(ExecutionResultListener.class);

    private static final String EXECUTION_RESULT_VALUE_TYPE =
            "spring.json.value.default.type=com.maesungan.onprem.event.execution.ExecutionResultEvent";
    private static final String TRUSTED_PACKAGES =
            "spring.json.trusted.packages=com.maesungan.onprem.event.*";
    private static final String USE_TYPE_HEADERS =
            "spring.json.use.type.headers=false";

    private final ExecutionResultLedgerService executionResultLedgerService;

    public ExecutionResultListener(ExecutionResultLedgerService executionResultLedgerService) {
        this.executionResultLedgerService = executionResultLedgerService;
    }

    @KafkaListener(
            id = "ledger-execution-result-listener",
            topics = KafkaTopics.EXECUTION_RESULT,
            groupId = "${spring.kafka.consumer.group-id}",
            properties = {
                    EXECUTION_RESULT_VALUE_TYPE,
                    TRUSTED_PACKAGES,
                    USE_TYPE_HEADERS
            }
    )
    public void listenExecutionResult(@Payload ExecutionResultEvent event) {
        log.info(
                "Received execution result event. executionId={}, orderId={}, accountId={}, stockCode={}",
                event.executionId(),
                event.orderId(),
                event.accountId(),
                event.stockCode()
        );
        executionResultLedgerService.reflectExecutionResult(event);
    }
}
