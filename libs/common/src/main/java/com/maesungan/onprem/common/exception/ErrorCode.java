package com.maesungan.onprem.common.exception;

public enum ErrorCode {

    ACCOUNT_NOT_FOUND(404, "ACCOUNT_NOT_FOUND", "Account not found."),
    ACCOUNT_BALANCE_NOT_FOUND(404, "ACCOUNT_BALANCE_NOT_FOUND", "Account balance not found."),
    ACCOUNT_ALREADY_EXISTS(409, "ACCOUNT_ALREADY_EXISTS", "Account already exists."),
    CONTEST_NOT_FOUND(404, "CONTEST_NOT_FOUND", "Contest not found."),
    CONTEST_NOT_JOINABLE(400, "CONTEST_NOT_JOINABLE", "Contest is not joinable."),
    ORDER_NOT_FOUND(404, "ORDER_NOT_FOUND", "Order not found."),
    HOLDING_NOT_FOUND(404, "HOLDING_NOT_FOUND", "Holding not found."),
    INSUFFICIENT_HOLDING_QUANTITY(400, "INSUFFICIENT_HOLDING_QUANTITY", "Insufficient holding quantity."),
    EOD_BATCH_NOT_FOUND(404, "EOD_BATCH_NOT_FOUND", "EOD batch run not found."),
    RECONCILIATION_NOT_FOUND(404, "RECONCILIATION_NOT_FOUND", "Reconciliation result not found."),
    INVALID_DEPOSIT_AMOUNT(400, "INVALID_DEPOSIT_AMOUNT", "Deposit amount must be greater than zero."),
    INVALID_REQUEST(400, "INVALID_REQUEST", "Invalid request."),
    DUPLICATE_MEMBER_EMAIL(409, "DUPLICATE_MEMBER_EMAIL", "Member email already exists."),
    DUPLICATE_MEMBER_LOGIN_ID(409, "DUPLICATE_MEMBER_LOGIN_ID", "Member login id already exists."),
    DUPLICATE_MEMBER_PHONE(409, "DUPLICATE_MEMBER_PHONE", "Member phone already exists."),
    REQUEST_ID_CONFLICT(409, "REQUEST_ID_CONFLICT", "Request id was already used with a different request body."),
    MEMBER_NOT_FOUND(404, "MEMBER_NOT_FOUND", "Member not found."),
    INVALID_MEMBER_PASSWORD(401, "INVALID_MEMBER_PASSWORD", "Member password does not match."),
    INACTIVE_MEMBER(403, "INACTIVE_MEMBER", "Member is not active."),
    MEMBER_SUSPENDED(403, "MEMBER_SUSPENDED", "Member account is suspended due to too many failed login attempts."),
    INVALID_MEMBER_UPDATE(400, "INVALID_MEMBER_UPDATE", "At least one member field must be provided."),
    EOD_BATCH_ALREADY_RUNNING(409, "EOD_BATCH_ALREADY_RUNNING", "EOD batch is already running."),
    UNAUTHORIZED(401, "UNAUTHORIZED", "Authentication failed."),
    NOT_FOUND(404, "NOT_FOUND", "Resource not found."),
    INTERNAL_SERVER_ERROR(500, "INTERNAL_SERVER_ERROR", "Internal server error.");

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
