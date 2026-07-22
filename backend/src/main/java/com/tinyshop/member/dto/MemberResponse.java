package com.tinyshop.member.dto;

import com.tinyshop.member.Member;

import java.math.BigDecimal;

public record MemberResponse(
        String email,
        String name,
        String phone,
        String postcode,
        String address,
        String addressDetail,
        String gradeName,
        BigDecimal discountRate,
        Long totalPurchaseAmount,
        String role
) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(
                member.getEmail(),
                member.getName(),
                member.getPhone(),
                member.getPostcode(),
                member.getAddress(),
                member.getAddressDetail(),
                member.getGrade().getName(),
                member.getGrade().getDiscountRate(),
                member.getTotalPurchaseAmount(),
                member.getRole().name()
        );
    }
}
