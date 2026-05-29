package com.maesungan.onprem.ledger.pnl.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountPnlResponse(
        Long accountId,
        Long initialAsset,
        Long currentAsset,
        Long totalPnl,
        BigDecimal totalPnlRate,
        Long realizedPnl,
        Long unrealizedPnl,
        List<DailyPnlResponse> dailyPnl,
        List<StockPnlResponse> stockPnl
) {
}
