package com.suvadhari.adminapi.entity.postgresql;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One of Sri Lanka's nine provinces (reference data, official census code as id). */
@Entity
@Table(name = "provinces")
public class Province extends AuditedEntity<Short> {

    @Id
    @Column(name = "province_id")
    private Short id;

    @Column(name = "province_name", nullable = false, unique = true, length = 50)
    private String name;

    protected Province() {
    }

    @Override
    public Short getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
