package com.maesungan.onprem.ledger.batch.eod.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.ledger.batch.eod.dto.EodRunRequest;
import com.maesungan.onprem.ledger.batch.eod.dto.EodRunResponse;
import com.maesungan.onprem.ledger.batch.eod.dto.EodStatusResponse;
import com.maesungan.onprem.ledger.batch.eod.service.EodBatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "EOD Batch", description = "Ledger EOD batch API")
@RestController
@RequestMapping("/api/ledger/eod")
public class EodBatchController {

    private final EodBatchService eodBatchService;

    public EodBatchController(EodBatchService eodBatchService) {
        this.eodBatchService = eodBatchService;
    }

    @Operation(summary = "Run EOD batch")
    @PostMapping("/run")
    public ApiResponse<EodRunResponse> runEod(
            @RequestBody(required = false) EodRunRequest request
    ) {
        LocalDate targetDate = request == null ? null : request.targetDate();
        return ApiResponse.success(eodBatchService.run(targetDate));
    }

    @Operation(summary = "Get EOD batch status")
    @GetMapping("/status")
    public ApiResponse<EodStatusResponse> getStatus(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate targetDate
    ) {
        return ApiResponse.success(eodBatchService.getStatus(targetDate));
    }
}
