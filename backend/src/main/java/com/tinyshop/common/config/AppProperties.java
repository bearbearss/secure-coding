package com.tinyshop.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Cors cors,
        Upload upload,
        Login login
) {
    public record Jwt(String secret, long accessTokenExpirationMs) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Upload(String dir, List<String> allowedContentTypes, long maxFileSizeBytes) {
    }

    public record Login(int maxAttempts, int lockoutMinutes) {
    }
}
