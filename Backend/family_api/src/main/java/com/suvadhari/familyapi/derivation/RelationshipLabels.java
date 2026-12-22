package com.suvadhari.familyapi.derivation;

import java.time.LocalDate;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;

/** Labels for stored connections, describing member A's role (e.g. "Mother", "Stepfather", "Spouses"). */
public final class RelationshipLabels {

    private RelationshipLabels() {
    }

    public static String storedEdge(RelationshipType type, ParentageType parentage, UnionStatus unionStatus,
                                    LocalDate effectiveTo, Gender memberAGender) {
        return switch (type) {
            case PARENT_OF -> parentage == ParentageType.LEGAL_GUARDIAN
                    ? KinshipLabels.guardian()
                    : KinshipLabels.descent(Kinship.PARENT, 1, 0, memberAGender, Lineage.of(parentage), null, false);
            case SPOUSE_OF -> spouses(unionStatus, effectiveTo);
            case SIBLING_OF -> parentage == null ? "Siblings"
                    : KinshipLabels.capitalize(parentage.name().toLowerCase(java.util.Locale.ROOT)) + " siblings";
        };
    }

    private static String spouses(UnionStatus status, LocalDate effectiveTo) {
        if (status == UnionStatus.DIVORCED || (effectiveTo != null && (status == null || status.isCurrent()))) {
            return "Former spouses";
        }
        if (status == UnionStatus.SEPARATED) {
            return "Spouses (separated)";
        }
        if (status == UnionStatus.WIDOWED) {
            return "Spouses (widowed)";
        }
        return "Spouses";
    }
}
