package com.tinyshop.product.dto;

import com.tinyshop.product.ProductOption;

public record ProductOptionResponse(
        Long id,
        String size,
        String color,
        int stockQuantity
) {
    public static ProductOptionResponse from(ProductOption option) {
        return new ProductOptionResponse(
                option.getId(), option.getSize().name(), option.getColor().name(), option.getStockQuantity());
    }
}
