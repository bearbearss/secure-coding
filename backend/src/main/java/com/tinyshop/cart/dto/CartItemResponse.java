package com.tinyshop.cart.dto;

import com.tinyshop.cart.CartItem;

import java.time.LocalDateTime;

public record CartItemResponse(
        Long id,
        Long productOptionId,
        Long productId,
        String productCode,
        String productName,
        String size,
        String color,
        Long unitPrice,
        int quantity,
        Long subtotal,
        LocalDateTime addedAt
) {
    public static CartItemResponse from(CartItem item) {
        var option = item.getProductOption();
        var product = option.getProduct();
        long unitPrice = product.getBasePrice();
        return new CartItemResponse(
                item.getId(),
                option.getId(),
                product.getId(),
                product.getProductCode(),
                product.getName(),
                option.getSize().name(),
                option.getColor().name(),
                unitPrice,
                item.getQuantity(),
                unitPrice * item.getQuantity(),
                item.getAddedAt()
        );
    }
}
