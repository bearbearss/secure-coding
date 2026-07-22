package com.tinyshop.member.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInMs,
        MemberResponse member
) {
    public static LoginResponse of(String accessToken, long expiresInMs, MemberResponse member) {
        return new LoginResponse(accessToken, "Bearer", expiresInMs, member);
    }
}
