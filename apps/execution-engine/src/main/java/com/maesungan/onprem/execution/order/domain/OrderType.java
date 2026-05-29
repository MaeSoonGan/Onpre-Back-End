package com.maesungan.onprem.execution.order.domain;

public enum OrderType {
    BUY,
    SELL;

    public boolean isBuy() {
        return this == BUY;
    }

    public boolean isSell() {
        return this == SELL;
    }
}
