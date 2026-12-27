package com.suvadhari.notificationapi.config;

import java.time.Duration;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Typed view of the {@code app.*} settings in application.yml. Validated at startup. */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Cors cors,
        @Valid @NotNull Internal internal,
        @Valid @NotNull Notifications notifications) {

    public record Jwt(
            @NotBlank(message = "JWT_SECRET must be set (the same value as admin_api's)")
            @Size(min = 32, message = "JWT_SECRET must be at least 32 characters (256 bits) for HS256")
            String secret,
            @NotBlank String issuer) {
    }

    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }

    /** apiKey: what other services send as X-Internal-Api-Key to create notifications. Blank = closed. */
    public record Internal(String apiKey) {
    }

    /**
     * retention: notifications older than this are deleted. pageSize / maxPageSize: feed paging.
     */
    public record Notifications(
            @NotNull Duration retention,
            @Min(1) @Max(100) int pageSize,
            @Min(1) @Max(200) int maxPageSize) {
    }
}
