package com.maesungan.onprem.execution.execution.controller;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.execution.config.GlobalExceptionHandler;
import com.maesungan.onprem.execution.config.ServiceAuthFilter;
import com.maesungan.onprem.execution.execution.dto.ExecutionHistoryResponse;
import com.maesungan.onprem.execution.execution.dto.ExecutionItemResponse;
import com.maesungan.onprem.execution.execution.service.ExecutionQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExecutionQueryController.class)
@Import({GlobalExceptionHandler.class, ServiceAuthFilter.class})
@TestPropertySource(properties = "service.auth.token=test-token")
class ExecutionQueryControllerTest {

    private static final String AUTHORIZATION = "Bearer test-token";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExecutionQueryService executionQueryService;

    @Test
    void getExecutionHistoryReturnsExecutionHistory() throws Exception {
        when(executionQueryService.getExecutionHistory(5001L)).thenReturn(executionHistoryResponse());

        mockMvc.perform(get("/api/executions/5001")
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderId").value(5001))
                .andExpect(jsonPath("$.data.totalExecutedQuantity").value(10))
                .andExpect(jsonPath("$.data.totalExecutedAmount").value(719600))
                .andExpect(jsonPath("$.data.averagePrice").value(71960))
                .andExpect(jsonPath("$.data.executions[0].executionId").value(8001));
    }

    @Test
    void getExecutionHistoryReturnsNotFoundWhenOrderDoesNotExist() throws Exception {
        when(executionQueryService.getExecutionHistory(5001L))
                .thenThrow(new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        mockMvc.perform(get("/api/executions/5001")
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void apiRequestsRequireValidBearerToken() throws Exception {
        mockMvc.perform(get("/api/executions/5001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer wrong-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    private ExecutionHistoryResponse executionHistoryResponse() {
        return new ExecutionHistoryResponse(
                5001L,
                10L,
                719600L,
                71960L,
                List.of(new ExecutionItemResponse(
                        8001L,
                        72000L,
                        6L,
                        432000L,
                        LocalDateTime.of(2026, 5, 28, 10, 16, 2)
                ))
        );
    }
}
