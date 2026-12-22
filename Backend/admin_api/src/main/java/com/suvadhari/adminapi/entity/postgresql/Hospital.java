package com.suvadhari.adminapi.entity.postgresql;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A hospital and where it is (WGS 84 latitude / longitude). */
@Entity
@Table(name = "hospitals")
public class Hospital extends AuditedEntity<UUID> {

    @Id
    @Column(name = "hospital_id")
    private UUID id;

    @Column(name = "hospital_name", nullable = false, unique = true, length = 200)
    private String name;

    @Column(nullable = false, columnDefinition = "text")
    private String address;

    @Column(name = "province_id", nullable = false)
    private Short provinceId;

    @Column(name = "district_id", nullable = false)
    private Short districtId;

    @Column(name = "phone_number", nullable = false, length = 30)
    private String phoneNumber;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    protected Hospital() {
    }

    public Hospital(String name, String address, Short provinceId, Short districtId, String phoneNumber, String email,
                    BigDecimal latitude, BigDecimal longitude) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.address = address;
        this.provinceId = provinceId;
        this.districtId = districtId;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public Short getProvinceId() {
        return provinceId;
    }

    public Short getDistrictId() {
        return districtId;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }
}
