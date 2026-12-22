package com.suvadhari.familyapi.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.suvadhari.familyapi.common.util.Enums;

/** The state of a SPOUSE_OF connection. Past marriages are kept, not overwritten. */
public enum UnionStatus {
    CURRENT,
    SEPARATED,
    DIVORCED,
    WIDOWED;

    public boolean isCurrent() {
        return this == CURRENT;
    }

    @JsonCreator
    public static UnionStatus fromValue(String value) {
        return Enums.parse(UnionStatus.class, value);
    }
}
