package com.suvadhari.familyapi.entity;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.familyapi.model.FamilyGroupStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * A family network: an organisational container. Being in the same group says nothing about
 * being related; only {@link FamilyRelationship} rows do. Who may do what is on each linked
 * member's {@code accessRole}.
 */
@Entity
@Table(name = "family_groups")
public class FamilyGroup extends AuditedEntity {

    @Column(name = "family_name", nullable = false, length = 120)
    private String familyName;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private FamilyGroupStatus status = FamilyGroupStatus.ACTIVE;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected FamilyGroup() {
    }

    public FamilyGroup(UUID id, String familyName, String description) {
        super(id);
        this.familyName = familyName;
        this.description = description;
    }

    public boolean isActive() {
        return status == FamilyGroupStatus.ACTIVE;
    }

    public void rename(String familyName, String description) {
        this.familyName = familyName;
        this.description = description;
    }

    public boolean isDeleted() {
        return status == FamilyGroupStatus.DELETED;
    }

    /** Soft delete: the network disappears for everyone; its rows stay for the audit history. */
    public void delete(Instant at) {
        this.status = FamilyGroupStatus.DELETED;
        this.deletedAt = at;
    }

    public void archive(Instant at) {
        this.status = FamilyGroupStatus.ARCHIVED;
        this.archivedAt = at;
    }

    public String getFamilyName() {
        return familyName;
    }

    public String getDescription() {
        return description;
    }

    public FamilyGroupStatus getStatus() {
        return status;
    }

    public Instant getArchivedAt() {
        return archivedAt;
    }
}
