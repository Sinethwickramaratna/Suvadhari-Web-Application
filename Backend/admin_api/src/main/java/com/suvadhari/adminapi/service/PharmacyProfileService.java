package com.suvadhari.adminapi.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.entity.mongodb.PharmacyProfile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

/** Pharmacy business details in MongoDB (collection pharmacy_profiles, keyed by user id). */
@Service
public class PharmacyProfileService {

    private static final Logger log = LoggerFactory.getLogger(PharmacyProfileService.class);

    private final MongoTemplate mongo;

    public PharmacyProfileService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public boolean isLicenseTaken(String licenseNumber) {
        return mongo.exists(query(where("pharmacy_license_number").is(licenseNumber)), PharmacyProfile.class);
    }

    public void create(UUID userId, String pharmacyName, String licenseNumber) {
        mongo.insert(new PharmacyProfile(userId, pharmacyName, licenseNumber));
        log.info("Created pharmacy profile for user {}", userId);
    }

    /** Compensation when the PostgreSQL side of a registration fails after the profile was written. */
    public void delete(UUID userId) {
        mongo.remove(query(where("_id").is(userId.toString())), PharmacyProfile.class);
        log.warn("Removed pharmacy profile for user {} (registration rolled back)", userId);
    }

    public Optional<PharmacyProfile> find(UUID userId) {
        return Optional.ofNullable(mongo.findById(userId.toString(), PharmacyProfile.class));
    }
}
