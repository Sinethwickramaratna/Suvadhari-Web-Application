package com.suvadhari.adminapi.model;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonCreator;

/** Account roles. Stored in roles.role_name and put in JWTs as the upper-case name; Spring authorities are {@code ROLE_<name>}. */
public enum Role {
    PATIENT,
    DOCTOR,
    ADMIN,
    PHARMACY;

    public String authority() {
        return "ROLE_" + name();
    }

    /** Display form used in e-mails, e.g. "Pharmacy". */
    public String displayName() {
        return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
    }

    /** Accepts "PATIENT", "Patient" or "patient". */
    @JsonCreator
    public static Role fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown role: " + value);
        }
    }
}
