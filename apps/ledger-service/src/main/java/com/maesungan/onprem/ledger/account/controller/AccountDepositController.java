package com.maesungan.onprem.ledger.account.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.account.dto.AccountDepositRequest;
import com.maesungan.onprem.ledger.account.dto.AccountDepositResponse;
import com.maesungan.onprem.ledger.account.service.AccountDepositService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Account Deposit", description = "원장 시스템 입금 처리 API")
@RestController
@RequestMapping("/api/accounts")
public class AccountDepositController {

    private final AccountDepositService accountDepositService;

    public AccountDepositController(AccountDepositService accountDepositService) {
        this.accountDepositService = accountDepositService;
    }

    @Operation(
            summary = "입금 처리",
            description = "특정 계좌에 가상 자금을 입금하고 account_transactions에 입금 거래 이력을 기록합니다."
    )
    @PostMapping("/{accountId}/deposit")
    public ApiResponse<AccountDepositResponse> deposit(
            @Parameter(description = "계좌 ID", example = "1001")
            @PathVariable Long accountId,
            @Valid @RequestBody AccountDepositRequest request
    ) {
        return ApiResponse.success(accountDepositService.deposit(accountId, request));
    }
}
