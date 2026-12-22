package com.suvadhari.adminapi.model;

import java.util.List;
import java.util.Locale;

/** ABO/Rh blood groups accepted for a patient. */
public final class BloodTypes {

    public static final List<String> ALL = List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    /** For bean validation of request fields. */
    public static final String REGEX = "^(?i)(A|B|AB|O)[+-]$";
    public static final String MESSAGE = "Blood type must be one of A+, A-, B+, B-, AB+, AB-, O+ or O-";

    private BloodTypes() {
    }

    public static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }
}
