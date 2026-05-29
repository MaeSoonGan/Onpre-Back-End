package com.maesungan.onprem.execution.order.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.execution.order.dto.OrderStatusResponse;
import com.maesungan.onprem.execution.order.dto.PendingOrdersResponse;
import com.maesungan.onprem.execution.order.service.OrderQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "체결엔진 - 주문 관리", description = "주문 상태와 미체결 주문을 조회하는 API")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/orders")
public class OrderQueryController {

    private final OrderQueryService orderQueryService;

    public OrderQueryController(OrderQueryService orderQueryService) {
        this.orderQueryService = orderQueryService;
    }

    @Operation(
            summary = "주문 상태 조회",
            description = "특정 주문의 현재 상태를 조회합니다. MTS에서 사용자가 주문 후 주문의 접수, 체결, 부분체결, 취소, 거부 상태를 확인할 때 사용합니다."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "주문 상태 조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "인증 실패"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "존재하지 않는 주문 ID")
    })
    @GetMapping("/{orderId:\\d+}")
    public ApiResponse<OrderStatusResponse> getOrderStatus(
            @Parameter(description = "주문 ID", example = "5001")
            @PathVariable Long orderId
    ) {
        return ApiResponse.success(orderQueryService.getOrderStatus(orderId));
    }

    @Operation(
            summary = "미체결 주문 목록 조회",
            description = "특정 계좌의 미체결 주문 목록을 조회합니다. MTS의 미체결 탭에서 주문 정정 또는 취소 대상을 확인할 때 사용합니다."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "미체결 주문 목록 조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "accountId 누락 또는 잘못된 요청"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "인증 실패")
    })
    @GetMapping("/pending")
    public ApiResponse<PendingOrdersResponse> getPendingOrders(
            @Parameter(description = "계좌 ID", example = "1001")
            @RequestParam Long accountId
    ) {
        return ApiResponse.success(orderQueryService.getPendingOrders(accountId));
    }
}
