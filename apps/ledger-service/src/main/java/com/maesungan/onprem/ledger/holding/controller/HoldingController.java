package com.maesungan.onprem.ledger.holding.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.holding.dto.HoldingDetailResponse;
import com.maesungan.onprem.ledger.holding.dto.HoldingListResponse;
import com.maesungan.onprem.ledger.holding.service.HoldingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Holdings", description = "원장 시스템 보유종목 API")
@RestController
@RequestMapping("/api/accounts")
public class HoldingController {

    private final HoldingService holdingService;

    public HoldingController(HoldingService holdingService) {
        this.holdingService = holdingService;
    }

    @Operation(
            summary = "보유종목 목록 조회",
            description = "특정 계좌의 현재 보유종목 목록을 조회합니다."
    )
    @GetMapping("/{accountId}/holdings")
    public ApiResponse<HoldingListResponse> getHoldings(
            @Parameter(description = "계좌 ID", example = "1001")
            @PathVariable Long accountId
    ) {
        return ApiResponse.success(holdingService.getHoldings(accountId));
    }

    @Operation(
            summary = "특정 종목 보유 상세 조회",
            description = "특정 계좌의 특정 보유종목 상세 정보와 매수 이력을 조회합니다."
    )
    @GetMapping("/{accountId}/holdings/{stockCode}")
    public ApiResponse<HoldingDetailResponse> getHoldingDetail(
            @Parameter(description = "계좌 ID", example = "1001")
            @PathVariable Long accountId,
            @Parameter(description = "종목 코드", example = "005930")
            @PathVariable String stockCode
    ) {
        return ApiResponse.success(holdingService.getHoldingDetail(accountId, stockCode));
    }
}
