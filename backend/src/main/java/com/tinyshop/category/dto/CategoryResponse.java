package com.tinyshop.category.dto;

import com.tinyshop.category.Category;

import java.util.List;

public record CategoryResponse(
        Long id,
        String name,
        List<CategoryResponse> children
) {
    public static CategoryResponse of(Category category, List<CategoryResponse> children) {
        return new CategoryResponse(category.getId(), category.getName(), children);
    }

    public static CategoryResponse leaf(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), List.of());
    }
}
