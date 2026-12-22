package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A hospital department a doctor can be assigned to (reference data). */
@Entity
@Table(name = "departments")
public class Department extends AuditedEntity<UUID> {

    @Id
    @Column(name = "department_id")
    private UUID id;

    @Column(name = "department_name", nullable = false, unique = true, length = 100)
    private String name;

    protected Department() {
    }

    public Department(String name) {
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
