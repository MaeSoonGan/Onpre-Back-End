package com.maesungan.onprem.execution.order.domain;

public enum PriceType {
    MARKET,
    LIMIT;

    public boolean requiresOrderPrice() {
        return this == LIMIT;
    }
}
