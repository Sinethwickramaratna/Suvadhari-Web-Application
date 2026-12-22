package com.suvadhari.adminapi.entity.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A row of the roles table; role_name is a {@link com.suvadhari.adminapi.model.Role} name. */
@Entity
@Table(name = "roles")
public class RoleEntity extends AuditedEntity<UUID> {

    @Id
    @Column(name = "role_id")
    private UUID id;

    @Column(name = "role_name", nullable = false, unique = true, length = 20)
    private String name;

    protected RoleEntity() {
    }

    public RoleEntity(String name) {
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
