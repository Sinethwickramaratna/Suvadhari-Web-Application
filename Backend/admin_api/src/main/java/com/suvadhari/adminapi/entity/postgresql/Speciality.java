package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A doctor's medical speciality (reference data). */
@Entity
@Table(name = "specialities")
public class Speciality extends AuditedEntity<UUID> {

    @Id
    @Column(name = "speciality_id")
    private UUID id;

    @Column(name = "speciality_name", nullable = false, unique = true, length = 100)
    private String name;

    protected Speciality() {
    }

    public Speciality(String name) {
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
