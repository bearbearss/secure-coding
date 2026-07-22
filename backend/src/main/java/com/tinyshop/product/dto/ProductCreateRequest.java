package com.tinyshop.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProductCreateRequest(
        @NotBlank @Size(max = 50) String productCode,
        @NotBlank @Size(max = 200) String name,
        @NotNull @Positive Long basePrice,
        @Size(max = 100) String manufacturer,
        String description,
        @NotNull Long categoryId,
        @NotEmpty @Valid List<ProductOptionRequest> options
) {
}
