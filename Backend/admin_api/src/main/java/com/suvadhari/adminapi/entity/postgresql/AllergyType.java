package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Category of an allergy, e.g. Food or Drug (reference data). */
@Entity
@Table(name = "allergy_types")
public class AllergyType extends AuditedEntity<UUID> {

    @Id
    @Column(name = "allergy_type_id")
    private UUID id;

    @Column(name = "type_name", nullable = false, unique = true, length = 100)
    private String name;

    protected AllergyType() {
    }

    public AllergyType(String name) {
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
