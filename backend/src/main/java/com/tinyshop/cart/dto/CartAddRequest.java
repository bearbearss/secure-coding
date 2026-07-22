package com.tinyshop.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CartAddRequest(
        @NotNull Long productOptionId,
        @Min(1) int quantity
) {
}
