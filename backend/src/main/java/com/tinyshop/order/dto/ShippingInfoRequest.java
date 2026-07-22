package com.tinyshop.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShippingInfoRequest(
        @NotBlank @Size(max = 50) String recipientName,

        @NotBlank @Pattern(regexp = "^01[0-9]-?\\d{3,4}-?\\d{4}$", message = "휴대전화 번호 형식이 올바르지 않습니다.")
        String recipientPhone,

        @NotBlank @Size(max = 10) String postcode,
        @NotBlank @Size(max = 255) String address,
        @Size(max = 255) String addressDetail
) {
}
