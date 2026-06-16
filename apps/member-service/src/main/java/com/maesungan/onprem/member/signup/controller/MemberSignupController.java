package com.maesungan.onprem.member.signup.controller;

import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.common.response.ErrorResponse;
import com.maesungan.onprem.event.member.MemberCommandResultStatus;
import com.maesungan.onprem.member.signup.dto.MemberCommandResponse;
import com.maesungan.onprem.member.signup.dto.MemberDeleteRequest;
import com.maesungan.onprem.member.signup.dto.MemberLoginIdFindRequest;
import com.maesungan.onprem.member.signup.dto.MemberLoginVerifyRequest;
import com.maesungan.onprem.member.signup.dto.MemberPasswordChangeRequest;
import com.maesungan.onprem.member.signup.dto.MemberPasswordResetRequest;
import com.maesungan.onprem.member.signup.dto.MemberSignupRequest;
import com.maesungan.onprem.member.signup.dto.MemberUpdateRequest;
import com.maesungan.onprem.member.signup.service.MemberSignupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Member Signup", description = "On-premise member signup API")
@RestController
@RequestMapping("/api/members")
public class MemberSignupController {

    private final MemberSignupService memberSignupService;

    public MemberSignupController(MemberSignupService memberSignupService) {
        this.memberSignupService = memberSignupService;
    }

    @Operation(summary = "Create member", description = "Creates a member and publishes the signup result event.")
    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<MemberCommandResponse>> signup(@Valid @RequestBody MemberSignupRequest request) {
        return toResponseEntity(memberSignupService.signup(request));
    }

    @Operation(summary = "Verify login", description = "Verifies a member password and publishes the login result event.")
    @PostMapping("/login/verify")
    public ResponseEntity<ApiResponse<MemberCommandResponse>> verifyLogin(@Valid @RequestBody MemberLoginVerifyRequest request) {
        return toResponseEntity(memberSignupService.verifyLogin(request));
    }

    @Operation(summary = "Find login id", description = "Finds a member login id and publishes the result event.")
    @PostMapping("/login-id/find")
    public ResponseEntity<ApiResponse<MemberCommandResponse>> findLoginId(@Valid @RequestBody MemberLoginIdFindRequest request) {
        return toResponseEntity(memberSignupService.findLoginId(request));
    }

    @Operation(summary = "Change password", description = "Changes a member password and publishes the result event.")
    @PostMapping("/password/change")
    public ResponseEntity<ApiResponse<MemberCommandResponse>> changePassword(@Valid @RequestBody MemberPasswordChangeRequest request) {
        return toResponseEntity(memberSignupService.changePassword(request));
    }

    @Operation(summary = "Reset password", description = "Resets a member password and publishes the result event.")
    @PostMapping("/password/reset")
    public ResponseEntity<ApiResponse<MemberCommandResponse>> resetPassword(@Valid @RequestBody MemberPasswordResetRequest request) {
        return toResponseEntity(memberSignupService.resetPassword(request));
    }

    @Operation(summary = "Delete member", description = "Deletes a member and publishes the result event.")
    @PostMapping("/delete")
    public ResponseEntity<ApiResponse<MemberCommandResponse>> deleteMember(@Valid @RequestBody MemberDeleteRequest request) {
        return toResponseEntity(memberSignupService.deleteMember(request));
    }

    @Operation(summary = "Update member", description = "Updates member profile fields and publishes the result event.")
    @PostMapping("/update")
    public ResponseEntity<ApiResponse<MemberCommandResponse>> updateMember(@Valid @RequestBody MemberUpdateRequest request) {
        return toResponseEntity(memberSignupService.updateMember(request));
    }

    private ResponseEntity<ApiResponse<MemberCommandResponse>> toResponseEntity(MemberCommandResponse response) {
        if (response.status() == MemberCommandResultStatus.SUCCESS) {
            return ResponseEntity.ok(ApiResponse.success(response));
        }

        ErrorCode errorCode = toErrorCode(response.reason());
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(new ApiResponse<>(
                        false,
                        response,
                        new ErrorResponse(errorCode.getCode(), errorCode.getMessage())
                ));
    }

    private ErrorCode toErrorCode(String reason) {
        if (reason == null) {
            return ErrorCode.INVALID_REQUEST;
        }

        for (ErrorCode errorCode : ErrorCode.values()) {
            if (errorCode.getCode().equals(reason)) {
                return errorCode;
            }
        }

        return ErrorCode.INVALID_REQUEST;
    }
}
