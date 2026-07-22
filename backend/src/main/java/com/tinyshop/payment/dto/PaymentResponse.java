package com.tinyshop.payment.dto;

import com.tinyshop.payment.Payment;

import java.time.LocalDateTime;

public record PaymentResponse(
        String paymentNumber,
        String method,
        Long amount,
        LocalDateTime paidAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getPaymentNumber(), payment.getMethod().name(),
                payment.getAmount(), payment.getPaidAt());
    }
}
