package com.suvadhari.adminapi.security;

import java.util.UUID;

import com.suvadhari.adminapi.common.error.ApiException;

import org.springframework.security.oauth2.jwt.Jwt;

/** Reads the caller's identity from a validated access token. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UUID id(Jwt jwt) {
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ApiException.unauthorized("Invalid access token");
        }
    }
}
