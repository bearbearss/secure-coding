package com.tinyshop.member.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Email @Size(max = 255) String email,

        // 최소 8자, 영문/숫자 각 1자 이상 포함 (KISA 보안기능 - 취약한 비밀번호 정책 방지)
        @NotBlank
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
                message = "비밀번호는 영문과 숫자를 포함하여 8자 이상이어야 합니다.")
        String password,

        @NotBlank @Size(max = 50) String name,

        @NotBlank @Pattern(regexp = "^01[0-9]-?\\d{3,4}-?\\d{4}$", message = "휴대전화 번호 형식이 올바르지 않습니다.")
        String phone,

        @Size(max = 10) String postcode,
        @Size(max = 255) String address,
        @Size(max = 255) String addressDetail
) {
}
