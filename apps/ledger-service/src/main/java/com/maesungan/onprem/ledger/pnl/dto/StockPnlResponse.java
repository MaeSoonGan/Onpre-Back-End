package com.maesungan.onprem.ledger.pnl.dto;

import java.math.BigDecimal;

public record StockPnlResponse(
        String stockCode,
        String stockName,
        Long pnl,
        BigDecimal pnlRate
) {
}
