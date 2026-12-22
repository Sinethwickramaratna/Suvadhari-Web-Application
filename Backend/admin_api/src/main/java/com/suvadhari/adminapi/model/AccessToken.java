package com.suvadhari.adminapi.model;

import java.time.Instant;

/** A signed JWT access token and when it expires. */
public record AccessToken(String value, Instant expiresAt, long expiresInSeconds) {
}
