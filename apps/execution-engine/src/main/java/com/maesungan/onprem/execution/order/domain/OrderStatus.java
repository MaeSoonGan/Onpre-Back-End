package com.maesungan.onprem.execution.order.domain;

public enum OrderStatus {
    ACCEPTED,
    FILLED,
    PARTIAL_FILLED,
    CANCELED,
    REJECTED;

    public boolean isPending() {
        return this == ACCEPTED || this == PARTIAL_FILLED;
    }

    public boolean isTerminal() {
        return this == FILLED || this == CANCELED || this == REJECTED;
    }
}
