package com.suvadhari.familyapi.config;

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
        @Valid @NotNull AdminApi adminApi,
        @Valid @NotNull NotificationApi notificationApi,
        @Valid @NotNull Family family) {

    /** Verification only: the tokens are minted by admin_api with the same secret and issuer. */
    public record Jwt(
            @NotBlank(message = "JWT_SECRET must be set (the same value as admin_api's)")
            @Size(min = 32, message = "JWT_SECRET must be at least 32 characters (256 bits) for HS256")
            String secret,
            @NotBlank String issuer) {
    }

    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }

    /** Key callers of this service's /internal/** endpoints must present. Blank = endpoints disabled. */
    public record Internal(String apiKey) {

        public boolean enabled() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    /** admin_api, the owner of users and patient profiles. */
    public record AdminApi(
            @NotBlank String baseUrl,
            String internalApiKey,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout) {
    }

    /**
     * notification_api, which shows notifications to users. family_api writes each notification to its
     * outbox in the same transaction as the change, and a background job delivers it (with retries).
     */
    public record NotificationApi(
            @NotBlank String baseUrl,
            String internalApiKey,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout,
            boolean dispatchEnabled,
            @NotNull Duration dispatchInterval,
            @Min(1) int maxAttempts) {
    }

    public record Family(
            @Min(2) @Max(2000) int maxMembersPerGroup,
            @Min(1) int maxOwnedGroupsPerUser,
            @NotNull Duration invitationTtl,
            @Min(2) @Max(8) int maxDerivationGenerations) {
    }
}
