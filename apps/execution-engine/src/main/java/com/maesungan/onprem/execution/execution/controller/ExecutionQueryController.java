package com.maesungan.onprem.execution.execution.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.execution.execution.dto.ExecutionHistoryResponse;
import com.maesungan.onprem.execution.execution.service.ExecutionQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "체결엔진 - 체결 관리", description = "주문별 체결 이력을 조회하는 API")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/executions")
public class ExecutionQueryController {

    private final ExecutionQueryService executionQueryService;

    public ExecutionQueryController(ExecutionQueryService executionQueryService) {
        this.executionQueryService = executionQueryService;
    }

    @Operation(
            summary = "체결 내역 조회",
            description = "특정 주문의 체결 내역을 조회합니다. 하나의 주문이 여러 번 부분체결될 수 있으므로 주문별 체결 목록, 총 체결 수량, 총 체결 금액, 평균 체결가를 함께 제공합니다."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "체결 내역 조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "인증 실패"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "존재하지 않는 주문 ID")
    })
    @GetMapping("/{orderId:\\d+}")
    public ApiResponse<ExecutionHistoryResponse> getExecutionHistory(
            @Parameter(description = "주문 ID", example = "5001")
            @PathVariable Long orderId
    ) {
        return ApiResponse.success(executionQueryService.getExecutionHistory(orderId));
    }
}
