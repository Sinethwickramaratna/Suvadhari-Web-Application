package com.suvadhari.familyapi.derivation;

import com.suvadhari.familyapi.model.ParentageType;

/**
 * How a relative is connected, folded over every link on the path. A single adoptive or step link
 * makes the whole connection adoptive / step: only an all-biological path is a hereditary lineage.
 */
public enum Lineage {
    /** Every link is a recorded biological parent-child link. The only hereditary lineage. */
    BIOLOGICAL(0),
    /** The path uses a sibling link whose kind was not recorded. Not assumed to be biological. */
    UNKNOWN(1),
    ADOPTIVE(2),
    STEP(3),
    LEGAL_GUARDIAN(4),
    /** Connected through a marriage (spouse, in-laws). */
    MARRIAGE(5);

    private final int rank;

    Lineage(int rank) {
        this.rank = rank;
    }

    /** Lower is closer to a biological connection. */
    int rank() {
        return rank;
    }

    /** The lineage of a path extended by one more link. */
    Lineage then(Lineage next) {
        return next.rank > rank ? next : this;
    }

    boolean isCloserThan(Lineage other) {
        return rank < other.rank;
    }

    static Lineage of(ParentageType parentage) {
        if (parentage == null) {
            return UNKNOWN;
        }
        return switch (parentage) {
            case BIOLOGICAL -> BIOLOGICAL;
            case ADOPTIVE -> ADOPTIVE;
            case STEP -> STEP;
            case LEGAL_GUARDIAN -> LEGAL_GUARDIAN;
        };
    }
}
