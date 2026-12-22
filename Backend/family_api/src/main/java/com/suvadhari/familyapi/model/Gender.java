package com.suvadhari.familyapi.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.suvadhari.familyapi.common.util.Enums;

/** Same values as admin_api's users.gender. Optional for unregistered relatives. */
public enum Gender {
    MALE,
    FEMALE,
    OTHER;

    @JsonCreator
    public static Gender fromValue(String value) {
        return Enums.parse(Gender.class, value);
    }
}
