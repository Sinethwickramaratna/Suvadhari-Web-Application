package com.suvadhari.adminapi.model;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonCreator;

/** Stored upper case; accepts "Male", "male" or "MALE" from clients. */
public enum Gender {
    MALE,
    FEMALE,
    OTHER;

    @JsonCreator
    public static Gender fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Gender.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown gender: " + value);
        }
    }
}
