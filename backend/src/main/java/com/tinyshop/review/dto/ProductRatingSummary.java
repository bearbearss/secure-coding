package com.tinyshop.review.dto;

public record ProductRatingSummary(
        Double averageRating,
        long reviewCount
) {
}
