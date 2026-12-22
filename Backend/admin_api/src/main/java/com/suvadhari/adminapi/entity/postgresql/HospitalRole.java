package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A job role for hospital staff, e.g. Hospital Administrator (reference data). */
@Entity
@Table(name = "hospital_roles")
public class HospitalRole extends AuditedEntity<UUID> {

    @Id
    @Column(name = "hospital_role_id")
    private UUID id;

    @Column(name = "role_name", nullable = false, unique = true, length = 100)
    private String name;

    protected HospitalRole() {
    }

    public HospitalRole(String name) {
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
