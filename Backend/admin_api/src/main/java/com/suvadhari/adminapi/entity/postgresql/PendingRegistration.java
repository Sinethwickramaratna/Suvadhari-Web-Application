package com.suvadhari.adminapi.entity.postgresql;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.adminapi.model.Role;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A sign-up waiting for its e-mail to be verified. Secrets are already hashed or encrypted. */
@Entity
@Table(name = "pending_registrations")
public class PendingRegistration extends AuditedEntity<UUID> {

    @Id
    @Column(name = "pending_registration_id")
    private UUID id;

    @Column(name = "user_name", nullable = false, length = 30)
    private String username;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_name", nullable = false, length = 20)
    private Role role;

    /** {@link com.suvadhari.adminapi.model.ProfileDetails} serialised as JSON (jsonb column). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "profile_data", nullable = false)
    private String profileData;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected PendingRegistration() {
    }

    public PendingRegistration(String username, String email, String passwordHash, Role role,
                               String profileData, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.profileData = profileData;
        this.expiresAt = expiresAt;
    }

    /** Moves the sign-up to another address and restarts its expiry. */
    public void changeEmail(String newEmail, Instant newExpiresAt) {
        this.email = newEmail;
        this.expiresAt = newExpiresAt;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getProfileData() {
        return profileData;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
