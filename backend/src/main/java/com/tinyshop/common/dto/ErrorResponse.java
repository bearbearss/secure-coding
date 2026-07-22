package com.tinyshop.common.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String code,
        String message,
        List<FieldErrorItem> errors
) {
    public static ErrorResponse of(int status, String code, String message) {
        return new ErrorResponse(LocalDateTime.now(), status, code, message, List.of());
    }

    public static ErrorResponse of(int status, String code, String message, List<FieldErrorItem> errors) {
        return new ErrorResponse(LocalDateTime.now(), status, code, message, errors);
    }

    public record FieldErrorItem(String field, String reason) {
    }
}
