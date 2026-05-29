package com.maesungan.onprem.ledger.pnl.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyPnlResponse(
        LocalDate date,
        Long totalAsset,
        BigDecimal dailyReturn,
        BigDecimal cumulativeReturn
) {
}
