package com.suvadhari.familyapi.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.MemberStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * A person in one family network: either a relative entered by the family (no account), or
 * linked to an existing CHMS account ({@code userId}, admin_api's users.user_id). A link is only
 * made when that user accepts an invitation (or created the network). This service never creates
 * accounts or patient records.
 *
 * <p>For linked members the account is the authoritative profile; the name / birth date / gender
 * columns keep what the family entered, used only as a fallback (e.g. directory unavailable).
 */
@Entity
@Table(name = "family_members")
public class FamilyMember extends AuditedEntity {

    @Column(name = "family_group_id", nullable = false, updatable = false)
    private UUID familyGroupId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10)
    private Gender gender;

    @Column(name = "is_registered_user", nullable = false)
    private boolean registeredUser;

    @Enumerated(EnumType.STRING)
    @Column(name = "access_role", nullable = false, length = 20)
    private AccessRole accessRole = AccessRole.NONE;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_status", nullable = false, length = 20)
    private MemberStatus status = MemberStatus.ACTIVE;

    @Column(name = "removed_at")
    private Instant removedAt;

    protected FamilyMember() {
    }

    /** A relative without a linked account. */
    public static FamilyMember unlinked(UUID id, UUID familyGroupId, String firstName, String lastName,
                                        LocalDate dateOfBirth, Gender gender) {
        FamilyMember member = new FamilyMember(id, familyGroupId);
        member.updateProfile(firstName, lastName, dateOfBirth, gender);
        return member;
    }

    /** The network creator's own record, linked to their account from the start. */
    public static FamilyMember owner(UUID id, UUID familyGroupId, UUID userId, String firstName, String lastName) {
        FamilyMember member = new FamilyMember(id, familyGroupId);
        member.updateProfile(firstName, lastName, null, null);
        member.linkTo(userId, AccessRole.OWNER);
        return member;
    }

    private FamilyMember(UUID id, UUID familyGroupId) {
        super(id);
        this.familyGroupId = familyGroupId;
    }

    public boolean isActive() {
        return status == MemberStatus.ACTIVE;
    }

    public boolean isLinkedTo(UUID candidateUserId) {
        return userId != null && userId.equals(candidateUserId);
    }

    public void updateProfile(String firstName, String lastName, LocalDate dateOfBirth, Gender gender) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
    }

    /** Links an account after it consented (accepted invitation). */
    public void linkTo(UUID userId, AccessRole role) {
        this.userId = userId;
        this.registeredUser = true;
        this.accessRole = role;
    }

    /** The linked user left: the person stays in the tree, the account link and its access go. */
    public void unlink() {
        this.userId = null;
        this.registeredUser = false;
        this.accessRole = AccessRole.NONE;
    }

    public void changeAccessRole(AccessRole role) {
        this.accessRole = role;
    }

    public void remove(Instant at) {
        this.status = MemberStatus.REMOVED;
        this.removedAt = at;
        unlink();
    }

    public UUID getFamilyGroupId() {
        return familyGroupId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public boolean isRegisteredUser() {
        return registeredUser;
    }

    public AccessRole getAccessRole() {
        return accessRole;
    }

    public MemberStatus getStatus() {
        return status;
    }

    public Instant getRemovedAt() {
        return removedAt;
    }
}
