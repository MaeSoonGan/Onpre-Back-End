package com.maesungan.onprem.execution.execution.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.execution.execution.domain.ExecutionEntity;
import com.maesungan.onprem.execution.execution.dto.ExecutionHistoryResponse;
import com.maesungan.onprem.execution.execution.repository.ExecutionRepository;
import com.maesungan.onprem.execution.order.service.OrderQueryService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExecutionQueryServiceTest {

    private final ExecutionRepository executionRepository = mock(ExecutionRepository.class);
    private final OrderQueryService orderQueryService = mock(OrderQueryService.class);
    private final ExecutionQueryService executionQueryService = new ExecutionQueryService(
            executionRepository,
            orderQueryService
    );

    @Test
    void getExecutionHistoryReturnsAggregatedExecutions() {
        when(executionRepository.findByOrderIdOrderByExecutedAtAsc(5001L))
                .thenReturn(List.of(
                        execution(8001L, 72000L, 6L, 432000L, 16, 2),
                        execution(8002L, 71900L, 4L, 287600L, 18, 15)
                ));

        ExecutionHistoryResponse response = executionQueryService.getExecutionHistory(5001L);

        assertThat(response.orderId()).isEqualTo(5001L);
        assertThat(response.totalExecutedQuantity()).isEqualTo(10L);
        assertThat(response.totalExecutedAmount()).isEqualTo(719600L);
        assertThat(response.averagePrice()).isEqualTo(71960L);
        assertThat(response.executions()).hasSize(2);
        assertThat(response.executions().get(0).executionId()).isEqualTo(8001L);
        assertThat(response.executions().get(1).executionId()).isEqualTo(8002L);
    }

    @Test
    void getExecutionHistoryReturnsEmptyAggregationWhenOrderHasNoExecutions() {
        when(executionRepository.findByOrderIdOrderByExecutedAtAsc(5001L)).thenReturn(List.of());

        ExecutionHistoryResponse response = executionQueryService.getExecutionHistory(5001L);

        assertThat(response.totalExecutedQuantity()).isZero();
        assertThat(response.totalExecutedAmount()).isZero();
        assertThat(response.averagePrice()).isZero();
        assertThat(response.executions()).isEmpty();
    }

    @Test
    void getExecutionHistoryThrowsWhenOrderDoesNotExist() {
        BusinessException exception = new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        doThrow(exception).when(orderQueryService).validateOrderExists(5001L);

        assertThatThrownBy(() -> executionQueryService.getExecutionHistory(5001L))
                .isSameAs(exception);
        verify(executionRepository, never()).findByOrderIdOrderByExecutedAtAsc(5001L);
    }

    private ExecutionEntity execution(
            Long executionId,
            Long executedPrice,
            Long executedQuantity,
            Long executedAmount,
            int minute,
            int second
    ) {
        return new ExecutionEntity(
                executionId,
                5001L,
                executedPrice,
                executedQuantity,
                executedAmount,
                LocalDateTime.of(2026, 5, 28, 10, minute, second)
        );
    }
}
