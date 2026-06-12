package com.maesungan.onprem.member.signup.controller;

import com.maesungan.onprem.common.response.ApiResponse;
import com.maesungan.onprem.member.signup.dto.MemberSignupRequest;
import com.maesungan.onprem.member.signup.dto.MemberSignupResponse;
import com.maesungan.onprem.member.signup.service.MemberSignupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
    public ApiResponse<MemberSignupResponse> signup(@Valid @RequestBody MemberSignupRequest request) {
        return ApiResponse.success(memberSignupService.signup(request));
    }
}
