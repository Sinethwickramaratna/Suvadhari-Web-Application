package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A patient. {@code patientId} is the generated, human-readable patient ID
 * (see {@code PatientIdGenerator}). Health observations are in MongoDB, keyed by it.
 */
@Entity
@Table(name = "patient_profiles")
public class PatientProfile extends AuditedEntity<String> {

    @Id
    @Column(name = "patient_id", length = 13)
    private String patientId;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    protected PatientProfile() {
    }

    public PatientProfile(String patientId, UUID userId) {
        this.patientId = patientId;
        this.userId = userId;
    }

    @Override
    public String getId() {
        return patientId;
    }

    public String getPatientId() {
        return patientId;
    }

    public UUID getUserId() {
        return userId;
    }
}
