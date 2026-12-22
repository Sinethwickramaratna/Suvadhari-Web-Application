package com.suvadhari.backend.model;

/** A patient found by name or patient ID (family member search). */
public record PatientMatch(String patientId, String firstName, String lastName, String fullName) {
}
