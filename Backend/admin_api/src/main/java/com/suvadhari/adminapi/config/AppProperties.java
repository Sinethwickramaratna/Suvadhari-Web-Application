package com.suvadhari.adminapi.config;

import java.time.Duration;
import java.util.List;

import jakarta.validation.Valid;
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
        @Valid @NotNull RefreshToken refreshToken,
        @Valid @NotNull Verification verification,
        @Valid @NotNull Cors cors,
        @Valid @NotNull RateLimit rateLimit,
        @Valid @NotNull Mail mail,
        @Valid @NotNull Seed seed,
        @Valid @NotNull Encryption encryption,
        @Valid @NotNull Mongo mongo,
        @Valid @NotNull Internal internal) {

    public record Jwt(
            @NotBlank(message = "JWT_SECRET must be set")
            @Size(min = 32, message = "JWT_SECRET must be at least 32 characters (256 bits) for HS256")
            String secret,
            @NotBlank String issuer,
            @NotNull Duration accessTokenTtl) {
    }

    public record RefreshToken(
            @NotNull Duration ttl,
            @NotNull Duration rememberMeTtl,
            @NotBlank String cookieName,
            @NotBlank String cookiePath,
            boolean cookieSecure,
            @NotBlank String cookieSameSite) {
    }

    public record Verification(
            @NotNull Duration registrationCodeTtl,
            @NotNull Duration passwordResetCodeTtl,
            @NotNull Duration pendingRegistrationTtl,
            @Min(1) int maxAttempts) {
    }

    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }

    public record RateLimit(@Min(1) int authRequestsPerMinute) {
    }

    public record Mail(boolean enabled, @NotBlank String fromAddress) {
    }

    public record Seed(boolean hospitals) {
    }

    public record Encryption(
            @NotBlank(message = "NATIONAL_ID_ENCRYPTION_KEY must be set (base64 of 32 random bytes)")
            String nationalIdKey) {
    }

    /** ensureIndexes: create the MongoDB indexes at startup. */
    public record Mongo(boolean ensureIndexes) {
    }

    /**
     * apiKey: shared secret other Suvadhari services send as X-Internal-Api-Key to call
     * /internal/**. Empty = the internal API is closed (every call answers 401).
     */
    public record Internal(String apiKey) {
    }
}
