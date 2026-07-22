package com.tinyshop.product.dto;

import com.tinyshop.product.Product;

import java.util.List;

public record ProductDetailResponse(
        Long id,
        String productCode,
        String name,
        Long basePrice,
        String manufacturer,
        String description,
        String categoryName,
        List<ProductOptionResponse> options,
        Double averageRating,
        long reviewCount
) {
    public static ProductDetailResponse of(Product product, List<ProductOptionResponse> options,
                                            Double averageRating, long reviewCount) {
        return new ProductDetailResponse(
                product.getId(), product.getProductCode(), product.getName(), product.getBasePrice(),
                product.getManufacturer(), product.getDescription(), product.getCategory().getName(),
                options, averageRating, reviewCount);
    }
}
