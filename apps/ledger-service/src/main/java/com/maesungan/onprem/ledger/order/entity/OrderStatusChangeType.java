package com.maesungan.onprem.ledger.order.entity;

public enum OrderStatusChangeType {
    ACCEPT,
    MODIFY,
    PARTIAL_FILL,
    FILL,
    CANCEL,
    PARTIAL_CANCEL,
    REJECT,
    EXPIRE
}
