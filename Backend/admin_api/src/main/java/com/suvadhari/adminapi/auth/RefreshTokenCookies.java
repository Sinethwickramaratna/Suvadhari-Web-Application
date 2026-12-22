package com.suvadhari.adminapi.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import com.suvadhari.adminapi.config.AppProperties;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * The refresh-token cookie: HttpOnly (JavaScript cannot read it), SameSite, and only sent
 * to /api/auth. With "remember me" it is persistent (Max-Age = remaining lifetime);
 * otherwise it is a session cookie that goes away when the browser closes.
 */
@Component
public class RefreshTokenCookies {

    private final AppProperties.RefreshToken settings;
    private final Clock clock;

    public RefreshTokenCookies(AppProperties properties, Clock clock) {
        this.settings = properties.refreshToken();
        this.clock = clock;
    }

    public String name() {
        return settings.cookieName();
    }

    public ResponseCookie issue(String token, Instant expiresAt, boolean rememberMe) {
        ResponseCookie.ResponseCookieBuilder cookie = base(token);
        if (rememberMe) {
            cookie.maxAge(Duration.between(clock.instant(), expiresAt));
        }
        return cookie.build();
    }

    public ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(settings.cookieName(), value)
                .httpOnly(true)
                .secure(settings.cookieSecure())
                .sameSite(settings.cookieSameSite())
                .path(settings.cookiePath());
    }
}
