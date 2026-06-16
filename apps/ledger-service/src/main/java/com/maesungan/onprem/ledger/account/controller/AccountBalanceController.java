package com.maesungan.onprem.ledger.account.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.account.dto.AccountBalanceResponse;
import com.maesungan.onprem.ledger.account.service.AccountBalanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Account Balance", description = "원장 시스템 계좌 잔고 API")
@RestController
@RequestMapping("/api/accounts")
public class AccountBalanceController {

    private final AccountBalanceService accountBalanceService;

    public AccountBalanceController(AccountBalanceService accountBalanceService) {
        this.accountBalanceService = accountBalanceService;
    }

    @Operation(
            summary = "계좌 잔고 조회",
            description = "원장 DB의 account_balances 테이블을 기준으로 특정 계좌의 확정 잔고 정보를 조회합니다."
    )
    @GetMapping("/{accountId}/balance")
    public ApiResponse<AccountBalanceResponse> getAccountBalance(
            @Parameter(description = "계좌 ID", example = "1001")
            @PathVariable Long accountId
    ) {
        return ApiResponse.success(accountBalanceService.getAccountBalance(accountId));
    }

    @Operation(
            summary = "Get account balance by member and contest",
            description = "Finds an account using memberId and contestId, then returns its balance."
    )
    @GetMapping("/members/{memberId}/contests/{contestId}/balance")
    public ApiResponse<AccountBalanceResponse> getAccountBalanceByMemberAndContest(
            @Parameter(description = "Member ID", example = "1")
            @PathVariable Long memberId,
            @Parameter(description = "Contest ID. 0 means the basic account.", example = "0")
            @PathVariable Long contestId
    ) {
        return ApiResponse.success(accountBalanceService.getAccountBalance(memberId, contestId));
    }
}
