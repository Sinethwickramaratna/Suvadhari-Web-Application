package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A hospital staff member (the ADMIN role) at one hospital. */
@Entity
@Table(name = "hospital_staff_profiles")
public class HospitalStaffProfile extends AuditedEntity<UUID> {

    @Id
    @Column(name = "staff_profile_id")
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "staff_id", nullable = false, length = 50)
    private String staffId;

    @Column(name = "hospital_id", nullable = false)
    private UUID hospitalId;

    @Column(name = "hospital_role_id", nullable = false)
    private UUID hospitalRoleId;

    protected HospitalStaffProfile() {
    }

    public HospitalStaffProfile(UUID userId, String staffId, UUID hospitalId, UUID hospitalRoleId) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.staffId = staffId;
        this.hospitalId = hospitalId;
        this.hospitalRoleId = hospitalRoleId;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getStaffId() {
        return staffId;
    }

    public UUID getHospitalId() {
        return hospitalId;
    }

    public UUID getHospitalRoleId() {
        return hospitalRoleId;
    }
}
