package com.tinyshop.order.dto;

import com.tinyshop.order.Order;

import java.time.LocalDateTime;

public record OrderSummaryResponse(
        Long id,
        String status,
        Long totalAmount,
        LocalDateTime orderDate,
        int itemCount
) {
    public static OrderSummaryResponse from(Order order) {
        return new OrderSummaryResponse(order.getId(), order.getStatus().name(), order.getTotalAmount(),
                order.getOrderDate(), order.getItems().size());
    }
}
