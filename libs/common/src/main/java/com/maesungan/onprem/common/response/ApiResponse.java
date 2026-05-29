package com.maesungan.onprem.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.maesungan.onprem.common.exception.CommonErrorCode;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        ErrorResponse error
) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static ApiResponse<Void> failure(String code, String message) {
        return new ApiResponse<>(false, null, new ErrorResponse(code, message));
    }

    public static ApiResponse<Void> failure(CommonErrorCode errorCode) {
        return failure(ErrorResponse.from(errorCode));
    }

    public static ApiResponse<Void> failure(ErrorResponse error) {
        return new ApiResponse<>(false, null, error);
    }
}
