package com.suvadhari.adminapi.config;

import com.suvadhari.adminapi.entity.mongodb.FamilyNetwork;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation;
import com.suvadhari.adminapi.entity.mongodb.PharmacyProfile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/** Creates the MongoDB indexes (idempotent). Turn off with MONGO_ENSURE_INDEXES=false. */
@Component
@ConditionalOnProperty(name = "app.mongo.ensure-indexes", havingValue = "true")
public class MongoIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MongoIndexInitializer.class);

    private final MongoTemplate mongo;

    public MongoIndexInitializer(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void run(ApplicationArguments args) {
        // one observation document per user
        mongo.indexOps(PatientObservation.class)
                .createIndex(new Index().on("user_id", Sort.Direction.ASC).unique().named("uq_user_id"));
        // a pharmacy license number belongs to one pharmacy
        mongo.indexOps(PharmacyProfile.class)
                .createIndex(new Index().on("pharmacy_license_number", Sort.Direction.ASC).unique()
                        .named("uq_pharmacy_license_number"));
        // "which networks is this patient in"
        mongo.indexOps(FamilyNetwork.class)
                .createIndex(new Index().on("members.patient_id", Sort.Direction.ASC).named("ix_members_patient_id"));
        log.info("MongoDB indexes are in place");
    }
}
