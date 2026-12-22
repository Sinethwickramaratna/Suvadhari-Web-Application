package com.suvadhari.adminapi.entity.postgresql;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.adminapi.model.RoleAssignmentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Gives a user a role. The sign-in role comes from the user's ACTIVE assignment. */
@Entity
@Table(name = "user_roles")
public class UserRole extends AuditedEntity<UUID> {

    @Id
    @Column(name = "user_role_id")
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoleAssignmentStatus status = RoleAssignmentStatus.ACTIVE;

    protected UserRole() {
    }

    public UserRole(UUID userId, UUID roleId, Instant assignedAt) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.roleId = roleId;
        this.assignedAt = assignedAt;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public RoleAssignmentStatus getStatus() {
        return status;
    }
}
