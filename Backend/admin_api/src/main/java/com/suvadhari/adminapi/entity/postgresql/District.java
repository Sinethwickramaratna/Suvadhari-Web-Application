package com.suvadhari.adminapi.entity.postgresql;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One of Sri Lanka's 25 districts (reference data, official census code as id). */
@Entity
@Table(name = "districts")
public class District extends AuditedEntity<Short> {

    @Id
    @Column(name = "district_id")
    private Short id;

    @Column(name = "district_name", nullable = false, unique = true, length = 50)
    private String name;

    @Column(name = "province_id", nullable = false)
    private Short provinceId;

    protected District() {
    }

    @Override
    public Short getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Short getProvinceId() {
        return provinceId;
    }
}
