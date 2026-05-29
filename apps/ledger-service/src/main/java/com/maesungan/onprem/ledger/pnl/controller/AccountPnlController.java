package com.maesungan.onprem.ledger.pnl.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.pnl.dto.AccountPnlResponse;
import com.maesungan.onprem.ledger.pnl.service.AccountPnlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Account PnL", description = "원장 시스템 수익률 분석 API")
@RestController
@RequestMapping("/api/accounts")
public class AccountPnlController {

    private final AccountPnlService accountPnlService;

    public AccountPnlController(AccountPnlService accountPnlService) {
        this.accountPnlService = accountPnlService;
    }

    @Operation(
            summary = "수익률 조회",
            description = "특정 계좌의 현재 손익과 EOD 일별 스냅샷 기준 수익률 추이를 조회합니다."
    )
    @GetMapping("/{accountId}/pnl")
    public ApiResponse<AccountPnlResponse> getPnl(
            @Parameter(description = "계좌 ID", example = "1001")
            @PathVariable Long accountId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        return ApiResponse.success(accountPnlService.getPnl(accountId, startDate, endDate));
    }
}
