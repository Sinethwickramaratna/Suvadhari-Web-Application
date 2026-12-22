package com.suvadhari.adminapi.entity.postgresql;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.adminapi.model.VerificationPurpose;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A one-time 6-digit code sent by e-mail. Only its SHA-256 hash is stored. */
@Entity
@Table(name = "verification_codes")
public class VerificationCode extends AuditedEntity<UUID> {

    @Id
    @Column(name = "verification_code_id")
    private UUID id;

    @Column(nullable = false, length = 254)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VerificationPurpose purpose;

    @Column(name = "code_hash", nullable = false, length = 64, columnDefinition = "bpchar(64)")
    private String codeHash;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected VerificationCode() {
    }

    public VerificationCode(String email, VerificationPurpose purpose, String codeHash, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.purpose = purpose;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
    }

    public void registerFailedAttempt() {
        attempts++;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public VerificationPurpose getPurpose() {
        return purpose;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
