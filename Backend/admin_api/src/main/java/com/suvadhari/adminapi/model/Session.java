package com.suvadhari.adminapi.model;

import java.time.Instant;

/** Result of login / refresh: what the controller needs for the body and the cookie. */
public record Session(Account account, AccessToken accessToken, String refreshToken, Instant refreshTokenExpiresAt,
                      boolean rememberMe, boolean firstLogin) {
}
