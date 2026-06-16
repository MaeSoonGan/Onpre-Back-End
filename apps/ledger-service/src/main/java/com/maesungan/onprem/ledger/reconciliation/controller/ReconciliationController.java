package com.maesungan.onprem.ledger.reconciliation.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.reconciliation.dto.ReconciliationResponse;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakStatus;
import com.maesungan.onprem.ledger.reconciliation.service.ReconciliationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Reconciliation", description = "Ledger reconciliation API")
@RestController
@RequestMapping("/api/ledger/reconciliation")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @Operation(summary = "Get reconciliation result")
    @GetMapping
    public ApiResponse<ReconciliationResponse> getReconciliation(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate targetDate,
            @RequestParam(required = false)
            ReconciliationBreakStatus status
    ) {
        return ApiResponse.success(reconciliationService.getReconciliation(targetDate, status));
    }
}
