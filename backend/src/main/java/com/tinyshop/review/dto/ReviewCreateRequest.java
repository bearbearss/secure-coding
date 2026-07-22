package com.tinyshop.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewCreateRequest(
        @NotNull Long orderItemId,
        @Min(1) @Max(5) int rating,
        @Size(max = 2000) String content
) {
}
