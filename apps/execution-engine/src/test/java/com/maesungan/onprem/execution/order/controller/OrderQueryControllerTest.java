package com.maesungan.onprem.execution.order.controller;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.execution.config.GlobalExceptionHandler;
import com.maesungan.onprem.execution.config.ServiceAuthFilter;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.dto.OrderStatusResponse;
import com.maesungan.onprem.execution.order.dto.PendingOrderResponse;
import com.maesungan.onprem.execution.order.dto.PendingOrdersResponse;
import com.maesungan.onprem.execution.order.service.OrderQueryService;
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

@WebMvcTest(OrderQueryController.class)
@Import({GlobalExceptionHandler.class, ServiceAuthFilter.class})
@TestPropertySource(properties = "service.auth.token=test-token")
class OrderQueryControllerTest {

    private static final String AUTHORIZATION = "Bearer test-token";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderQueryService orderQueryService;

    @Test
    void getOrderStatusReturnsOrderStatus() throws Exception {
        when(orderQueryService.getOrderStatus(5001L)).thenReturn(orderStatusResponse());

        mockMvc.perform(get("/api/orders/5001")
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderId").value(5001))
                .andExpect(jsonPath("$.data.accountId").value(1001))
                .andExpect(jsonPath("$.data.stockCode").value("005930"))
                .andExpect(jsonPath("$.data.orderType").value("BUY"))
                .andExpect(jsonPath("$.data.status").value("PARTIAL_FILLED"));
    }

    @Test
    void getOrderStatusReturnsNotFoundWhenOrderDoesNotExist() throws Exception {
        when(orderQueryService.getOrderStatus(5001L))
                .thenThrow(new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        mockMvc.perform(get("/api/orders/5001")
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void getPendingOrdersReturnsPendingOrders() throws Exception {
        when(orderQueryService.getPendingOrders(1001L))
                .thenReturn(new PendingOrdersResponse(List.of(pendingOrderResponse()).size(), List.of(pendingOrderResponse())));

        mockMvc.perform(get("/api/orders/pending")
                        .queryParam("accountId", "1001")
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.orders[0].orderId").value(5001))
                .andExpect(jsonPath("$.data.orders[0].remainQuantity").value(10));
    }

    @Test
    void getPendingOrdersReturnsBadRequestWhenAccountIdIsMissing() throws Exception {
        mockMvc.perform(get("/api/orders/pending")
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    }

    @Test
    void apiRequestsRequireAuthorizationHeader() throws Exception {
        mockMvc.perform(get("/api/orders/5001"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    private OrderStatusResponse orderStatusResponse() {
        return new OrderStatusResponse(
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                5L,
                5L,
                OrderStatus.PARTIAL_FILLED,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );
    }

    private PendingOrderResponse pendingOrderResponse() {
        return new PendingOrderResponse(
                5001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                0L,
                10L,
                OrderStatus.ACCEPTED,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        );
    }
}
