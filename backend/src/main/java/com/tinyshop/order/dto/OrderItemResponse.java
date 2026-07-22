package com.tinyshop.order.dto;

import com.tinyshop.order.OrderItem;

public record OrderItemResponse(
        Long id,
        Long productId,
        String productCode,
        String productName,
        String size,
        String color,
        int quantity,
        Long priceAtOrder,
        Long subtotal,
        boolean reviewed
) {
    public static OrderItemResponse from(OrderItem item, boolean reviewed) {
        var option = item.getProductOption();
        var product = option.getProduct();
        return new OrderItemResponse(
                item.getId(), product.getId(), product.getProductCode(), product.getName(),
                option.getSize().name(), option.getColor().name(), item.getQuantity(),
                item.getPriceAtOrder(), item.getPriceAtOrder() * item.getQuantity(), reviewed);
    }
}
