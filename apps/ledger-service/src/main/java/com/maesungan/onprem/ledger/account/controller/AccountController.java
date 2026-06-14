package com.maesungan.onprem.ledger.account.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.account.dto.AccountCreateRequest;
import com.maesungan.onprem.ledger.account.dto.AccountResponse;
import com.maesungan.onprem.ledger.account.service.AccountCreateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Account", description = "Account creation and lookup API")
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountCreateService accountCreateService;

    public AccountController(AccountCreateService accountCreateService) {
        this.accountCreateService = accountCreateService;
    }

    @Operation(
            summary = "Create account",
            description = "Creates a basic account for contestId 0 or a contest account for contestId greater than 0."
    )
    @PostMapping
    public ApiResponse<AccountResponse> createAccount(@Valid @RequestBody AccountCreateRequest request) {
        return ApiResponse.success(accountCreateService.createAccount(request));
    }

    @Operation(
            summary = "Get account by member and contest",
            description = "Finds an account using the memberId and contestId pair."
    )
    @GetMapping("/members/{memberId}/contests/{contestId}")
    public ApiResponse<AccountResponse> getAccount(
            @Parameter(description = "Member ID", example = "1")
            @PathVariable Long memberId,
            @Parameter(description = "Contest ID. 0 means the basic account.", example = "0")
            @PathVariable Long contestId
    ) {
        return ApiResponse.success(accountCreateService.getAccount(memberId, contestId));
    }
}
