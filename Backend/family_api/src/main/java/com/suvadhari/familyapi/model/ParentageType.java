package com.suvadhari.familyapi.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.suvadhari.familyapi.common.util.Enums;

/**
 * How a parent-child (or sibling) connection came about. Only BIOLOGICAL connections are
 * hereditary: adoptive, step and guardian connections are family or legal ties, never lineage.
 */
public enum ParentageType {
    BIOLOGICAL,
    ADOPTIVE,
    STEP,
    /** A legal guardianship: a direct relationship only, never followed to derive other relatives. */
    LEGAL_GUARDIAN;

    @JsonCreator
    public static ParentageType fromValue(String value) {
        return Enums.parse(ParentageType.class, value);
    }
}
