package com.suvadhari.familyapi.entity;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.familyapi.model.InvitationStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Asks an existing CHMS user to confirm they are a given member of a family network. Their
 * account is linked to that member only when they accept.
 */
@Entity
@Table(name = "family_invitations")
public class FamilyInvitation extends AuditedEntity {

    @Column(name = "family_group_id", nullable = false, updatable = false)
    private UUID familyGroupId;

    @Column(name = "family_member_id", nullable = false, updatable = false)
    private UUID familyMemberId;

    @Column(name = "invited_by", nullable = false, updatable = false)
    private UUID invitedBy;

    @Column(name = "invited_user_id", nullable = false, updatable = false)
    private UUID invitedUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "invitation_status", nullable = false, length = 20)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    protected FamilyInvitation() {
    }

    public FamilyInvitation(UUID id, UUID familyGroupId, UUID familyMemberId, UUID invitedBy, UUID invitedUserId,
                            Instant expiresAt) {
        super(id);
        this.familyGroupId = familyGroupId;
        this.familyMemberId = familyMemberId;
        this.invitedBy = invitedBy;
        this.invitedUserId = invitedUserId;
        this.expiresAt = expiresAt;
    }

    public boolean isPending() {
        return status == InvitationStatus.PENDING;
    }

    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public void accept(Instant at) {
        close(InvitationStatus.ACCEPTED, at);
        this.acceptedAt = at;
    }

    public void reject(Instant at) {
        close(InvitationStatus.REJECTED, at);
    }

    public void expire(Instant at) {
        close(InvitationStatus.EXPIRED, at);
    }

    public void cancel(Instant at) {
        close(InvitationStatus.CANCELLED, at);
    }

    private void close(InvitationStatus newStatus, Instant at) {
        if (!isPending()) {
            throw new IllegalStateException("Invitation " + getId() + " is already " + status);
        }
        this.status = newStatus;
        this.respondedAt = at;
    }

    public UUID getFamilyGroupId() {
        return familyGroupId;
    }

    public UUID getFamilyMemberId() {
        return familyMemberId;
    }

    public UUID getInvitedBy() {
        return invitedBy;
    }

    public UUID getInvitedUserId() {
        return invitedUserId;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }
}
