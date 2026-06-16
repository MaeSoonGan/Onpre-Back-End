package com.maesungan.onprem.execution.order.domain;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.List;

public enum OrderStatus {
    ACCEPTED("ACCEPTED"),
    OPEN("ACCEPTED"),
    FILLED("FILLED"),
    PARTIAL_FILLED("PARTIAL_FILLED"),
    PARTIALLY_FILLED("PARTIAL_FILLED"),
    CANCELED("CANCELED"),
    PARTIALLY_CANCELED("CANCELED"),
    REJECTED("REJECTED"),
    EXPIRED("CANCELED");

    private final String apiValue;

    OrderStatus(String apiValue) {
        this.apiValue = apiValue;
    }

    public static List<OrderStatus> pendingStatuses() {
        return List.of(ACCEPTED, OPEN, PARTIAL_FILLED, PARTIALLY_FILLED);
    }

    public boolean isPending() {
        return pendingStatuses().contains(this);
    }

    public boolean isTerminal() {
        return this == FILLED || this == CANCELED || this == PARTIALLY_CANCELED || this == REJECTED || this == EXPIRED;
    }

    @JsonValue
    public String getApiValue() {
        return apiValue;
    }
}
