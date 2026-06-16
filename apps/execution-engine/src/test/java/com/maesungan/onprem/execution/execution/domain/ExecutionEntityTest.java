package com.maesungan.onprem.execution.execution.domain;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ExecutionEntityTest {

    @Test
    void fromExecutedOrderCopiesOrderSnapshotAfterExecution() {
        OrderEntity order = OrderEntity.accept(
                5001L,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "Samsung Electronics",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        );
        LocalDateTime executedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);
        order.execute(6L, executedAt);

        ExecutionEntity execution = ExecutionEntity.fromExecutedOrder(order, 72000L, 6L, executedAt);

        assertThat(execution.getExecutionId()).isNull();
        assertThat(execution.getOrderId()).isEqualTo(5001L);
        assertThat(execution.getAccountId()).isEqualTo(1001L);
        assertThat(execution.getMemberId()).isEqualTo(3001L);
        assertThat(execution.getContestId()).isEqualTo(4001L);
        assertThat(execution.getStockId()).isEqualTo(9001L);
        assertThat(execution.getStockCode()).isEqualTo("005930");
        assertThat(execution.getStockName()).isEqualTo("Samsung Electronics");
        assertThat(execution.getOrderType()).isEqualTo(OrderType.BUY);
        assertThat(execution.getExecutedPrice()).isEqualTo(72000L);
        assertThat(execution.getExecutedQuantity()).isEqualTo(6L);
        assertThat(execution.getExecutedAmount()).isEqualTo(432000L);
        assertThat(execution.getRemainingQuantityAfter()).isEqualTo(4L);
        assertThat(execution.getOrderStatusAfter()).isEqualTo(OrderStatus.PARTIALLY_FILLED);
        assertThat(execution.getExecutedAt()).isEqualTo(executedAt);
        assertThat(execution.getCreatedAt()).isEqualTo(executedAt);
    }
}
