package com.tinyshop.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProductUpdateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull @Positive Long basePrice,
        @Size(max = 100) String manufacturer,
        String description,
        @NotNull Long categoryId
) {
}
