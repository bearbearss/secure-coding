package com.tinyshop.order.dto;

import com.tinyshop.order.Order;
import com.tinyshop.payment.dto.PaymentResponse;

import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String status,
        Long totalAmount,
        LocalDateTime orderDate,
        List<OrderItemResponse> items,
        ShippingInfoResponse shippingInfo,
        PaymentResponse payment
) {
    public static OrderResponse of(Order order, List<OrderItemResponse> items,
                                    ShippingInfoResponse shippingInfo, PaymentResponse payment) {
        return new OrderResponse(order.getId(), order.getStatus().name(), order.getTotalAmount(),
                order.getOrderDate(), items, shippingInfo, payment);
    }
}
