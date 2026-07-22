package com.tinyshop.product.dto;

import com.tinyshop.product.Product;

public record ProductSummaryResponse(
        Long id,
        String productCode,
        String name,
        Long basePrice,
        String manufacturer,
        String categoryName
) {
    public static ProductSummaryResponse from(Product product) {
        return new ProductSummaryResponse(
                product.getId(), product.getProductCode(), product.getName(),
                product.getBasePrice(), product.getManufacturer(), product.getCategory().getName());
    }
}
