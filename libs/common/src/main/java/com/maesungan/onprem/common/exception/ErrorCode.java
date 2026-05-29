package com.maesungan.onprem.common.exception;

public enum ErrorCode {

    ACCOUNT_NOT_FOUND(404, "ACCOUNT_NOT_FOUND", "존재하지 않는 계좌 ID입니다."),
    ACCOUNT_BALANCE_NOT_FOUND(404, "ACCOUNT_BALANCE_NOT_FOUND", "계좌 잔고 정보가 존재하지 않습니다."),
    ORDER_NOT_FOUND(404, "ORDER_NOT_FOUND", "존재하지 않는 주문 ID입니다."),
    HOLDING_NOT_FOUND(404, "HOLDING_NOT_FOUND", "존재하지 않는 보유 종목입니다."),
    INVALID_DEPOSIT_AMOUNT(400, "INVALID_DEPOSIT_AMOUNT", "입금 금액은 0보다 커야 합니다."),
    INVALID_REQUEST(400, "INVALID_REQUEST", "잘못된 요청입니다."),
    UNAUTHORIZED(401, "UNAUTHORIZED", "인증에 실패했습니다."),
    NOT_FOUND(404, "NOT_FOUND", "요청한 리소스를 찾을 수 없습니다."),
    INTERNAL_SERVER_ERROR(500, "INTERNAL_SERVER_ERROR", "서버 내부 오류가 발생했습니다.");

    private final int status;
    private final String code;
    private final String message;

    ErrorCode(int status, String code, String message) {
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
