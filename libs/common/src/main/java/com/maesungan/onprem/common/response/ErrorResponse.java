package com.maesungan.onprem.common.response;

public record ErrorResponse(
        String code,
        String message
) {
}
