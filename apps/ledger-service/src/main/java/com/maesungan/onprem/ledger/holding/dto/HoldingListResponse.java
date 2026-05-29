package com.maesungan.onprem.ledger.holding.dto;

import java.util.List;

public record HoldingListResponse(
        Long accountId,
        int totalCount,
        List<HoldingSummaryResponse> holdings
) {
}
