package com.maesungan.onprem.ledger.transaction.dto;

import java.util.List;

public record AccountTransactionListResponse(
        Long accountId,
        long totalCount,
        int page,
        int size,
        List<AccountTransactionResponse> transactions
) {
}
