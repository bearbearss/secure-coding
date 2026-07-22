package com.tinyshop.product.dto;

import com.tinyshop.product.Color;
import com.tinyshop.product.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ProductOptionRequest(
        @NotNull Size size,
        @NotNull Color color,
        @Min(0) int stockQuantity
) {
}
