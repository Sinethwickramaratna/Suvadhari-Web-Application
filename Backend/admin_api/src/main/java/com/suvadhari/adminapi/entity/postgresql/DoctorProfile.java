package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import com.suvadhari.adminapi.model.DoctorVerificationStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A doctor. The hospitals they work at are in {@link DoctorHospital}. */
@Entity
@Table(name = "doctor_profiles")
public class DoctorProfile extends AuditedEntity<UUID> {

    @Id
    @Column(name = "doctor_id")
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "medical_license_id", nullable = false, unique = true, length = 50)
    private String medicalLicenseId;

    @Column(name = "speciality_id", nullable = false)
    private UUID specialityId;

    @Column(name = "current_position", nullable = false, length = 100)
    private String currentPosition;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private DoctorVerificationStatus verificationStatus = DoctorVerificationStatus.PENDING;

    protected DoctorProfile() {
    }

    public DoctorProfile(UUID userId, String medicalLicenseId, UUID specialityId, String currentPosition) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.medicalLicenseId = medicalLicenseId;
        this.specialityId = specialityId;
        this.currentPosition = currentPosition;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getMedicalLicenseId() {
        return medicalLicenseId;
    }

    public UUID getSpecialityId() {
        return specialityId;
    }

    public String getCurrentPosition() {
        return currentPosition;
    }

    public DoctorVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }
}
