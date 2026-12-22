package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Category of a medical condition, e.g. Respiratory (reference data). */
@Entity
@Table(name = "medical_condition_types")
public class MedicalConditionType extends AuditedEntity<UUID> {

    @Id
    @Column(name = "condition_type_id")
    private UUID id;

    @Column(name = "type_name", nullable = false, unique = true, length = 100)
    private String name;

    protected MedicalConditionType() {
    }

    public MedicalConditionType(String name) {
        this.id = UUID.randomUUID();
        this.name = name;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
