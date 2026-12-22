package com.suvadhari.adminapi.entity.mongodb;

import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** A pharmacy account's business details. The document id is the owner's user_id. */
@Document(collection = "pharmacy_profiles")
public class PharmacyProfile extends AuditedDocument {

    @Id
    private String userId;

    @Field("pharmacy_name")
    private String pharmacyName;

    @Field("pharmacy_license_number")
    private String pharmacyLicenseNumber;

    protected PharmacyProfile() {
    }

    public PharmacyProfile(UUID userId, String pharmacyName, String pharmacyLicenseNumber) {
        this.userId = userId.toString();
        this.pharmacyName = pharmacyName;
        this.pharmacyLicenseNumber = pharmacyLicenseNumber;
    }

    public UUID getUserId() {
        return UUID.fromString(userId);
    }

    public String getPharmacyName() {
        return pharmacyName;
    }

    public String getPharmacyLicenseNumber() {
        return pharmacyLicenseNumber;
    }
}
