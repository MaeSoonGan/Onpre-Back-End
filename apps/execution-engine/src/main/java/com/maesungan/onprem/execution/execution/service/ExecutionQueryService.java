package com.maesungan.onprem.execution.execution.service;

import com.maesungan.onprem.execution.execution.domain.ExecutionEntity;
import com.maesungan.onprem.execution.execution.dto.ExecutionHistoryResponse;
import com.maesungan.onprem.execution.execution.repository.ExecutionRepository;
import com.maesungan.onprem.execution.order.service.OrderQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ExecutionQueryService {

    private final ExecutionRepository executionRepository;
    private final OrderQueryService orderQueryService;

    public ExecutionQueryService(
            ExecutionRepository executionRepository,
            OrderQueryService orderQueryService
    ) {
        this.executionRepository = executionRepository;
        this.orderQueryService = orderQueryService;
    }

    public ExecutionHistoryResponse getExecutionHistory(Long orderId) {
        orderQueryService.validateOrderExists(orderId);

        List<ExecutionEntity> executions = executionRepository.findByOrderIdOrderByExecutedAtAsc(orderId);
        return ExecutionHistoryResponse.from(orderId, executions);
    }
}
