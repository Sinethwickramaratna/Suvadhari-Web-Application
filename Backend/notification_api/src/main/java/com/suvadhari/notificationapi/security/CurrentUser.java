package com.suvadhari.notificationapi.security;

import java.util.UUID;

import com.suvadhari.notificationapi.common.error.ApiException;

import org.springframework.security.oauth2.jwt.Jwt;

/** The caller, read from a validated access token: admin_api's users.user_id and username. */
public record CurrentUser(UUID userId, String username) {

    public static CurrentUser from(Jwt jwt) {
        try {
            return new CurrentUser(UUID.fromString(jwt.getSubject()), jwt.getClaimAsString(JwtConfig.CLAIM_USERNAME));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ApiException.unauthorized("Invalid access token");
        }
    }
}
