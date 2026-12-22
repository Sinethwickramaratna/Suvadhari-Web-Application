package com.suvadhari.adminapi.service;

import java.util.Optional;

import com.suvadhari.adminapi.entity.mongodb.FamilyNetwork;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

/** Family networks in MongoDB (collection family_networks, keyed by the patient's patient_id). */
@Service
public class FamilyNetworkService {

    private final MongoTemplate mongo;

    public FamilyNetworkService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public Optional<FamilyNetwork> find(String patientId) {
        return Optional.ofNullable(mongo.findById(patientId, FamilyNetwork.class));
    }

    public FamilyNetwork save(FamilyNetwork network) {
        return mongo.save(network);
    }
}
