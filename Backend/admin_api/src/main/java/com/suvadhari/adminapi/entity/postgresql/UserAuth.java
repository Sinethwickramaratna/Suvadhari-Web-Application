package com.suvadhari.adminapi.entity.postgresql;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Credentials and the current session of one user. Login works with the user name
 * here or with users.email. The password is kept as a BCrypt hash and the refresh token
 * as a SHA-256 hash, so neither secret can be read back from the database.
 */
@Entity
@Table(name = "user_auth")
public class UserAuth extends AuditedEntity<UUID> {

    @Id
    @Column(name = "user_auth_id")
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "user_name", nullable = false, unique = true, length = 30)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "refresh_token_hash", length = 64, columnDefinition = "bpchar(64)")
    private String refreshTokenHash;

    @Column(name = "refresh_token_issued_at")
    private Instant refreshTokenIssuedAt;

    @Column(name = "refresh_token_expires_at")
    private Instant refreshTokenExpiresAt;

    @Column(name = "refresh_token_remember_me", nullable = false)
    private boolean refreshTokenRememberMe;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected UserAuth() {
    }

    public UserAuth(UUID userId, String username, String passwordHash) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    // --- session (refresh token) ---------------------------------------------

    public void startSession(String tokenHash, Instant issuedAt, Instant expiresAt, boolean rememberMe) {
        this.refreshTokenHash = tokenHash;
        this.refreshTokenIssuedAt = issuedAt;
        this.refreshTokenExpiresAt = expiresAt;
        this.refreshTokenRememberMe = rememberMe;
    }

    public void endSession() {
        this.refreshTokenHash = null;
        this.refreshTokenIssuedAt = null;
        this.refreshTokenExpiresAt = null;
        this.refreshTokenRememberMe = false;
    }

    public boolean hasActiveSession(Instant now) {
        return refreshTokenHash != null && refreshTokenExpiresAt != null && refreshTokenExpiresAt.isAfter(now);
    }

    public void changePassword(String newPasswordHash, Instant at) {
        this.passwordHash = newPasswordHash;
        this.passwordChangedAt = at;
        endSession();
    }

    public void recordLogin(Instant at) {
        this.lastLoginAt = at;
    }

    // --- accessors ---------------------------------------------------------------

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getRefreshTokenHash() {
        return refreshTokenHash;
    }

    public Instant getRefreshTokenIssuedAt() {
        return refreshTokenIssuedAt;
    }

    public Instant getRefreshTokenExpiresAt() {
        return refreshTokenExpiresAt;
    }

    public boolean isRefreshTokenRememberMe() {
        return refreshTokenRememberMe;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public Instant getPasswordChangedAt() {
        return passwordChangedAt;
    }
}
