package com.maesungan.onprem.ledger.transaction.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.transaction.dto.AccountTransactionListResponse;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import com.maesungan.onprem.ledger.transaction.service.AccountTransactionQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Account Transactions", description = "원장 시스템 거래내역 API")
@RestController
@RequestMapping("/api/accounts")
public class AccountTransactionController {

    private final AccountTransactionQueryService accountTransactionQueryService;

    public AccountTransactionController(AccountTransactionQueryService accountTransactionQueryService) {
        this.accountTransactionQueryService = accountTransactionQueryService;
    }

    @Operation(
            summary = "거래내역 조회",
            description = "특정 계좌의 확정 거래내역을 기간, 종목코드, 거래유형 조건으로 조회합니다."
    )
    @GetMapping("/{accountId}/transactions")
    public ApiResponse<AccountTransactionListResponse> getTransactions(
            @Parameter(description = "계좌 ID", example = "1001")
            @PathVariable Long accountId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,
            @RequestParam(required = false)
            String stockCode,
            @RequestParam(required = false)
            TransactionType type,
            @RequestParam(defaultValue = "1")
            int page,
            @RequestParam(defaultValue = "20")
            int size
    ) {
        return ApiResponse.success(accountTransactionQueryService.getTransactions(
                accountId,
                startDate,
                endDate,
                stockCode,
                type,
                page,
                size
        ));
    }
}
