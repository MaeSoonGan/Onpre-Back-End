package com.maesungan.onprem.execution.order.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void dbNativePendingStatusesAreIncludedInPendingLookup() {
        assertThat(OrderStatus.pendingStatuses())
                .containsExactly(
                        OrderStatus.ACCEPTED,
                        OrderStatus.OPEN,
                        OrderStatus.PARTIAL_FILLED,
                        OrderStatus.PARTIALLY_FILLED
                );
    }

    @Test
    void dbNativeStatusesAreSerializedAsApiContractStatuses() throws Exception {
        assertThat(objectMapper.writeValueAsString(OrderStatus.OPEN)).isEqualTo("\"ACCEPTED\"");
        assertThat(objectMapper.writeValueAsString(OrderStatus.PARTIALLY_FILLED)).isEqualTo("\"PARTIAL_FILLED\"");
        assertThat(objectMapper.writeValueAsString(OrderStatus.PARTIALLY_CANCELED)).isEqualTo("\"CANCELED\"");
        assertThat(objectMapper.writeValueAsString(OrderStatus.EXPIRED)).isEqualTo("\"CANCELED\"");
    }

    @Test
    void terminalStatusesIncludeDbNativeClosedStates() {
        assertThat(OrderStatus.FILLED.isTerminal()).isTrue();
        assertThat(OrderStatus.CANCELED.isTerminal()).isTrue();
        assertThat(OrderStatus.PARTIALLY_CANCELED.isTerminal()).isTrue();
        assertThat(OrderStatus.REJECTED.isTerminal()).isTrue();
        assertThat(OrderStatus.EXPIRED.isTerminal()).isTrue();
    }
}
