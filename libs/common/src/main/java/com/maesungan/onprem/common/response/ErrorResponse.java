package com.maesungan.onprem.common.response;

import com.maesungan.onprem.common.exception.CommonErrorCode;

public record ErrorResponse(
        String code,
        String message
) {

    public static ErrorResponse from(CommonErrorCode errorCode) {
        return new ErrorResponse(errorCode.getCode(), errorCode.getMessage());
    }
}
