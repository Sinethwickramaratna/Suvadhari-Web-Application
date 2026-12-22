package com.suvadhari.adminapi.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation.MedicalEntry;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation.Measurement;
import com.suvadhari.adminapi.model.MedicalEntryKind;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

/**
 * Patient observations in MongoDB (collection patient_observations, one document per patient).
 * Updates are read-modify-write with optimistic locking: if two edits of the same patient
 * race, the second fails with a conflict instead of overwriting the first.
 */
@Service
public class PatientObservationService {

    private static final Logger log = LoggerFactory.getLogger(PatientObservationService.class);
    static final int MAX_ENTRIES = 200;

    private final MongoTemplate mongo;
    private final AuditorAware<UUID> auditor;
    private final Clock clock;

    public PatientObservationService(MongoTemplate mongo, AuditorAware<UUID> auditor, Clock clock) {
        this.mongo = mongo;
        this.auditor = auditor;
        this.clock = clock;
    }

    /** An allergy or condition with its category already resolved to a name. */
    public record NewEntry(MedicalEntryKind kind, UUID typeId, String typeName, String name) {
    }

    /** Creates the document for a newly registered patient with what they entered at sign-up. */
    public void createForNewPatient(String patientId, UUID userId, Double weightKg, Double heightCm, String bloodType,
                                    List<NewEntry> entries) {
        PatientObservation doc = new PatientObservation(patientId, userId);
        Instant now = clock.instant();
        if (weightKg != null) {
            doc.addWeight(measurement(weightKg, PatientObservation.WEIGHT_UNIT, now, now));
        }
        if (heightCm != null) {
            doc.addHeight(measurement(heightCm, PatientObservation.HEIGHT_UNIT, now, now));
        }
        doc.setBloodType(bloodType);
        for (NewEntry entry : entries) {
            doc.addEntry(toEntry(entry, now));
        }
        mongo.insert(doc);
        log.info("Created observations for patient {}", patientId);
    }

    /** Compensation when the PostgreSQL side of a registration fails after the document was written. */
    public void delete(String patientId) {
        mongo.remove(query(where("_id").is(patientId)), PatientObservation.class);
        log.warn("Removed observations for patient {} (registration rolled back)", patientId);
    }

    public Optional<PatientObservation> find(String patientId) {
        return Optional.ofNullable(mongo.findById(patientId, PatientObservation.class));
    }

    public PatientObservation addMeasurements(String patientId, UUID userId, Double weightKg, Double heightCm,
                                              Instant measuredAt) {
        if (weightKg == null && heightCm == null) {
            throw ApiException.badRequest("Enter a weight, a height, or both");
        }
        Instant now = clock.instant();
        Instant when = measuredAt == null ? now : measuredAt;
        if (when.isAfter(now.plusSeconds(300))) {
            throw ApiException.badRequest("The measurement time cannot be in the future");
        }
        PatientObservation doc = findOrNew(patientId, userId);
        if (weightKg != null) {
            doc.addWeight(measurement(weightKg, PatientObservation.WEIGHT_UNIT, when, now));
        }
        if (heightCm != null) {
            doc.addHeight(measurement(heightCm, PatientObservation.HEIGHT_UNIT, when, now));
        }
        return mongo.save(doc);
    }

    public PatientObservation setBloodType(String patientId, UUID userId, String bloodType) {
        PatientObservation doc = findOrNew(patientId, userId);
        doc.setBloodType(bloodType);
        return mongo.save(doc);
    }

    public PatientObservation addEntry(String patientId, UUID userId, NewEntry entry) {
        PatientObservation doc = findOrNew(patientId, userId);
        if (doc.getMedicalEntries().size() >= MAX_ENTRIES) {
            throw ApiException.badRequest("You have reached the maximum number of allergies and conditions");
        }
        boolean duplicate = doc.getMedicalEntries().stream().anyMatch(e -> e.kind() == entry.kind()
                && e.typeId().equals(entry.typeId()) && e.name().equalsIgnoreCase(entry.name()));
        if (duplicate) {
            throw ApiException.conflict("This entry is already in your health record");
        }
        doc.addEntry(toEntry(entry, clock.instant()));
        return mongo.save(doc);
    }

    public PatientObservation removeEntry(String patientId, String entryId) {
        PatientObservation doc = find(patientId)
                .orElseThrow(() -> ApiException.notFound("Entry not found"));
        if (!doc.removeEntry(entryId)) {
            throw ApiException.notFound("Entry not found");
        }
        return mongo.save(doc);
    }

    private PatientObservation findOrNew(String patientId, UUID userId) {
        return find(patientId).orElseGet(() -> new PatientObservation(patientId, userId));
    }

    private Measurement measurement(double value, String unit, Instant measuredAt, Instant now) {
        return new Measurement(UUID.randomUUID().toString(), value, unit, measuredAt, now, currentUser());
    }

    private MedicalEntry toEntry(NewEntry entry, Instant now) {
        return new MedicalEntry(UUID.randomUUID().toString(), entry.kind(), entry.typeId(), entry.typeName(),
                entry.name(), now, currentUser());
    }

    private UUID currentUser() {
        return auditor.getCurrentAuditor().orElse(null);
    }
}
