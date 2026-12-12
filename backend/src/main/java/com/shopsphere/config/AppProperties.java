package com.shopsphere.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the "app.*" properties in application.properties. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Jwt jwt, Admin admin, Ai ai) {
    public record Cors(List<String> allowedOrigins) {}
    public record Jwt(String secret, int expirationHours) {}
    public record Admin(String email, String password) {}
    public record Ai(String apiKey, String baseUrl, String chatModel, String embeddingModel) {}
}
