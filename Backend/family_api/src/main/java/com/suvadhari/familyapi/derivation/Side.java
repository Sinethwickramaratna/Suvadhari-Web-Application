package com.suvadhari.familyapi.derivation;

import com.suvadhari.familyapi.model.Gender;

/** Which parent a relative two or more generations up is reached through. */
public enum Side {
    PATERNAL,
    MATERNAL;

    /** Null when the parent's gender is not known: no side is guessed. */
    static Side through(Gender parentGender) {
        if (parentGender == Gender.MALE) {
            return PATERNAL;
        }
        if (parentGender == Gender.FEMALE) {
            return MATERNAL;
        }
        return null;
    }
}
