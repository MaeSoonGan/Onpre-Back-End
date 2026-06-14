package com.maesungan.onprem.member.signup.client;

public record LedgerAccountCreateRequest(
        Long memberId,
        Long contestId
) {
}
