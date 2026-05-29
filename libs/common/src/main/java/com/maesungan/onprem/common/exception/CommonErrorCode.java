package com.maesungan.onprem.common.exception;

public enum CommonErrorCode {
    INVALID_REQUEST(400, "COMMON_400", "\uC798\uBABB\uB41C \uC694\uCCAD\uC785\uB2C8\uB2E4."),
    UNAUTHORIZED(401, "COMMON_401", "\uC778\uC99D\uC5D0 \uC2E4\uD328\uD588\uC2B5\uB2C8\uB2E4."),
    NOT_FOUND(404, "COMMON_404", "\uC694\uCCAD\uD55C \uB9AC\uC18C\uC2A4\uB97C \uCC3E\uC744 \uC218 \uC5C6\uC2B5\uB2C8\uB2E4."),
    INTERNAL_SERVER_ERROR(500, "COMMON_500", "\uC11C\uBC84 \uB0B4\uBD80 \uC624\uB958\uAC00 \uBC1C\uC0DD\uD588\uC2B5\uB2C8\uB2E4.");

    private final int status;
    private final String code;
    private final String message;

    CommonErrorCode(int status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
