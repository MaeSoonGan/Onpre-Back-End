package com.maesungan.onprem.common.exception;

public class BusinessException extends RuntimeException {

    private final int status;
    private final String code;

    public BusinessException(CommonErrorCode errorCode) {
        this(errorCode.getStatus(), errorCode.getCode(), errorCode.getMessage());
    }

    public BusinessException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
