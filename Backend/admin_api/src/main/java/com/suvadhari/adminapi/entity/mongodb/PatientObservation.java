package com.suvadhari.adminapi.entity.mongodb;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.model.MedicalEntryKind;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * A patient's health observations: one document per patient, keyed by patient_id.
 *
 * <ul>
 *   <li>weight (kg) and height (cm) readings, each with the time it was measured: the full
 *       history is kept, the latest reading is the current value;</li>
 *   <li>blood type;</li>
 *   <li>allergies and medical conditions as a list of points, each with its kind,
 *       its category (allergy_types / medical_condition_types in PostgreSQL) and a name.</li>
 * </ul>
 */
@Document(collection = "patient_observations")
public class PatientObservation extends AuditedDocument {

    public static final String WEIGHT_UNIT = "kg";
    public static final String HEIGHT_UNIT = "cm";

    @Id
    private String patientId;

    @Field("user_id")
    private UUID userId;

    @Field("blood_type")
    private String bloodType;

    @Field("weight_readings")
    private List<Measurement> weightReadings = new ArrayList<>();

    @Field("height_readings")
    private List<Measurement> heightReadings = new ArrayList<>();

    @Field("medical_entries")
    private List<MedicalEntry> medicalEntries = new ArrayList<>();

    protected PatientObservation() {
    }

    public PatientObservation(String patientId, UUID userId) {
        this.patientId = patientId;
        this.userId = userId;
    }

    /** One weight or height value at a point in time. */
    public record Measurement(
            @Field("reading_id") String readingId,
            Double value,
            String unit,
            @Field("measured_at") Instant measuredAt,
            @Field("created_at") Instant createdAt,
            @Field("created_by") UUID createdBy) {
    }

    /** One allergy or medical condition. */
    public record MedicalEntry(
            @Field("entry_id") String entryId,
            MedicalEntryKind kind,
            @Field("type_id") UUID typeId,
            @Field("type_name") String typeName,
            String name,
            @Field("created_at") Instant createdAt,
            @Field("created_by") UUID createdBy) {
    }

    public void addWeight(Measurement reading) {
        weightReadings.add(reading);
    }

    public void addHeight(Measurement reading) {
        heightReadings.add(reading);
    }

    public void addEntry(MedicalEntry entry) {
        medicalEntries.add(entry);
    }

    public boolean removeEntry(String entryId) {
        return medicalEntries.removeIf(e -> e.entryId().equals(entryId));
    }

    public Optional<Measurement> latestWeight() {
        return latest(weightReadings);
    }

    public Optional<Measurement> latestHeight() {
        return latest(heightReadings);
    }

    private static Optional<Measurement> latest(List<Measurement> readings) {
        return readings.stream().max(Comparator.comparing(Measurement::measuredAt)
                .thenComparing(Measurement::createdAt));
    }

    public String getPatientId() {
        return patientId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getBloodType() {
        return bloodType;
    }

    public void setBloodType(String bloodType) {
        this.bloodType = bloodType;
    }

    public List<Measurement> getWeightReadings() {
        return weightReadings;
    }

    public List<Measurement> getHeightReadings() {
        return heightReadings;
    }

    public List<MedicalEntry> getMedicalEntries() {
        return medicalEntries;
    }
}
