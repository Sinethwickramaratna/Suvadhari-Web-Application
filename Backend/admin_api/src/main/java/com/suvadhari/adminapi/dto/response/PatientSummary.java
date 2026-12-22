package com.suvadhari.adminapi.dto.response;

import java.util.List;

/** Dashboard header: who the patient is and their current (latest) readings. */
public record PatientSummary(String patientId, String name, Integer age, Double weight, Double height, String bloodType,
                             List<MedicalEntryView> medicalEntries) {
}
