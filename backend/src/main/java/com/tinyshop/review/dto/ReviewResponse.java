package com.tinyshop.review.dto;

import com.tinyshop.review.Review;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        String reviewerName,
        int rating,
        String content,
        String photoUrl,
        LocalDateTime createdAt
) {
    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                mask(review.getMember().getName()),
                review.getRating(),
                review.getContent(),
                review.getPhotoUrl(),
                review.getCreatedAt());
    }

    private static String mask(String name) {
        if (name == null || name.isBlank()) {
            return "익명";
        }
        if (name.length() <= 1) {
            return name;
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }
}
