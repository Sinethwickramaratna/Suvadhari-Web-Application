package com.suvadhari.adminapi.dto.response;

import java.time.Instant;

/**
 * Returned by login and refresh. The access token goes in the {@code Authorization: Bearer}
 * header; the refresh token is never in the body, only in an HttpOnly cookie.
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Instant expiresAt,
        UserResponse user) {
}
