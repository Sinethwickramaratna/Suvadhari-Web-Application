package com.suvadhari.adminapi.dto.response;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import com.suvadhari.adminapi.entity.mongodb.PatientObservation;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation.Measurement;

/** A patient's full observation record; readings are newest first. */
public record ObservationsResponse(
        String patientId,
        String bloodType,
        List<Reading> weightReadings,
        List<Reading> heightReadings,
        List<MedicalEntryView> medicalEntries,
        Instant updatedAt) {

    public record Reading(String readingId, Double value, String unit, Instant measuredAt) {
    }

    public static ObservationsResponse empty(String patientId) {
        return new ObservationsResponse(patientId, null, List.of(), List.of(), List.of(), null);
    }

    public static ObservationsResponse from(PatientObservation doc) {
        return new ObservationsResponse(doc.getPatientId(), doc.getBloodType(),
                readings(doc.getWeightReadings()), readings(doc.getHeightReadings()),
                doc.getMedicalEntries().stream().map(MedicalEntryView::from).toList(),
                doc.getUpdatedAt());
    }

    private static List<Reading> readings(List<Measurement> measurements) {
        return measurements.stream()
                .sorted(Comparator.comparing(Measurement::measuredAt).reversed())
                .map(m -> new Reading(m.readingId(), m.value(), m.unit(), m.measuredAt()))
                .toList();
    }
}
