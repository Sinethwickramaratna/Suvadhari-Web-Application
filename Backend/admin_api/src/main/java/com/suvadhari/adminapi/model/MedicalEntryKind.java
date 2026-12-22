package com.suvadhari.adminapi.model;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonCreator;

/** Whether a point in a patient's health record is an allergy or a medical condition. */
public enum MedicalEntryKind {
    ALLERGY,
    MEDICAL_CONDITION;

    @JsonCreator
    public static MedicalEntryKind fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return MedicalEntryKind.valueOf(value.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown entry kind: " + value);
        }
    }
}
