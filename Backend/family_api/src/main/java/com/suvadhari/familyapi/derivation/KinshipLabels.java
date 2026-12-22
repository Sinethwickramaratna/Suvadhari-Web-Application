package com.suvadhari.familyapi.derivation;

import java.util.Locale;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.UnionStatus;

/**
 * English labels for derived relationships. When the relative's gender is not known a neutral
 * word is used ("Parent's sibling", not a guessed "Uncle"); when the connecting parent's gender is
 * not known no paternal/maternal side is given.
 *
 * <p>Helpers build lower-case phrases; the public methods capitalize once at the end.
 */
final class KinshipLabels {

    private static final String[] ORDINALS = {"first", "second", "third", "fourth", "fifth", "sixth", "seventh"};

    private KinshipLabels() {
    }

    // --- descent lines -------------------------------------------------------------------------

    static String descent(Kinship kinship, int up, int down, Gender gender, Lineage lineage, Side side, boolean halfBlood) {
        String phrase = switch (kinship) {
            case PARENT -> withLineagePrefix(pick(gender, "father", "mother", "parent"), lineage, "adoptive ");
            case CHILD -> withLineagePrefix(pick(gender, "son", "daughter", "child"), lineage, "adopted ");
            case SIBLING -> sibling(gender, lineage, halfBlood);
            case GRANDPARENT -> sided(side, withLineagePrefix(ancestor(up, gender), lineage, "adoptive "));
            case GRANDCHILD -> withLineagePrefix(descendant(down, gender), lineage, "adoptive ");
            case AUNT_UNCLE -> withLineageSuffix(sided(side, auntUncle(up, gender)), lineage);
            case NIECE_NEPHEW -> withLineageSuffix(nieceNephew(down, gender), lineage);
            case COUSIN -> withLineageSuffix(sided(side, cousin(up, down)), lineage);
            default -> throw new IllegalArgumentException("Not a descent line: " + kinship);
        };
        return capitalize(phrase);
    }

    private static String sibling(Gender g, Lineage lineage, boolean halfBlood) {
        String base = pick(g, "brother", "sister", "sibling");
        if (lineage == Lineage.BIOLOGICAL && halfBlood) {
            return "half-" + base;
        }
        return withLineagePrefix(base, lineage, "adoptive ");
    }

    /** up=2 grandfather, 3 great-grandfather, 4 great-great-grandfather. */
    private static String ancestor(int up, Gender g) {
        return "great-".repeat(Math.max(0, up - 2)) + "grand" + pick(g, "father", "mother", "parent");
    }

    /** down=2 grandson, 3 great-grandson, ... */
    private static String descendant(int down, Gender g) {
        return "great-".repeat(Math.max(0, down - 2)) + "grand" + pick(g, "son", "daughter", "child");
    }

    /** up=2 uncle / aunt, 3 great-uncle / great-aunt (a grandparent's sibling), ... */
    private static String auntUncle(int up, Gender g) {
        if (g == Gender.MALE || g == Gender.FEMALE) {
            return "great-".repeat(Math.max(0, up - 2)) + pick(g, "uncle", "aunt", null);
        }
        return up == 2 ? "parent's sibling" : ancestor(up - 1, null) + "'s sibling";
    }

    /** down=2 nephew / niece, 3 grandnephew / grandniece, 4 great-grandnephew, ... */
    private static String nieceNephew(int down, Gender g) {
        if (g == Gender.MALE || g == Gender.FEMALE) {
            String base = pick(g, "nephew", "niece", null);
            return down == 2 ? base : "great-".repeat(down - 3) + "grand" + base;
        }
        return down == 2 ? "sibling's child" : "sibling's " + descendant(down - 1, null);
    }

    /** Cousin degree = min(up, down) - 1, removed = |up - down|. */
    private static String cousin(int up, int down) {
        int degree = Math.min(up, down) - 1;
        int removed = Math.abs(up - down);
        String ordinal = degree <= ORDINALS.length ? ORDINALS[degree - 1] : degree + "th";
        String removal = switch (removed) {
            case 0 -> "";
            case 1 -> " once removed";
            case 2 -> " twice removed";
            default -> " " + removed + " times removed";
        };
        return ordinal + " cousin" + removal;
    }

    // --- marriage, guardianship -------------------------------------------------------------------

    /** A spouse, current or past: "Wife", "Former husband", "Wife (separated)", "Husband (widowed)". */
    static String spouse(Gender g, UnionStatus status, boolean ended) {
        String base = pick(g, "husband", "wife", "spouse");
        if (status == UnionStatus.DIVORCED || (ended && (status == null || status == UnionStatus.CURRENT))) {
            return "Former " + base;
        }
        if (status == UnionStatus.SEPARATED) {
            return capitalize(base) + " (separated)";
        }
        if (status == UnionStatus.WIDOWED) {
            return capitalize(base) + " (widowed)";
        }
        return capitalize(base);
    }

    static String parentInLaw(Gender g) {
        return capitalize(pick(g, "father", "mother", "parent")) + "-in-law";
    }

    static String childInLaw(Gender g) {
        return capitalize(pick(g, "son", "daughter", "child")) + "-in-law";
    }

    static String siblingInLaw(Gender g) {
        return capitalize(pick(g, "brother", "sister", "sibling")) + "-in-law";
    }

    /** e.g. "Uncle (by marriage)", "Maternal aunt (by marriage)". */
    static String auntUncleByMarriage(int up, Gender g, Side side) {
        return capitalize(sided(side, auntUncle(up, g))) + " (by marriage)";
    }

    /** e.g. "Father's wife", "First cousin's husband": no step-relationship is assumed. */
    static String spouseOf(String relativeLabel, Gender g) {
        return relativeLabel + "'s " + pick(g, "husband", "wife", "spouse");
    }

    /** e.g. "Wife's son": a spouse's child who is not recorded as the root's own child. */
    static String childOf(String relativeLabel, Gender g) {
        return relativeLabel + "'s " + pick(g, "son", "daughter", "child");
    }

    static String guardian() {
        return "Legal guardian";
    }

    static String ward() {
        return "Ward";
    }

    // --- helpers ---------------------------------------------------------------------------------

    private static String pick(Gender g, String male, String female, String neutral) {
        if (g == Gender.MALE) {
            return male;
        }
        if (g == Gender.FEMALE) {
            return female;
        }
        return neutral;
    }

    /** "stepfather", "step-parent", "step-grandmother"; "adoptive father", "adopted son". */
    private static String withLineagePrefix(String base, Lineage lineage, String adoptiveWord) {
        return switch (lineage) {
            case STEP -> needsHyphen(base) ? "step-" + base : "step" + base;
            case ADOPTIVE -> adoptiveWord + base;
            default -> base;
        };
    }

    private static boolean needsHyphen(String base) {
        return base.startsWith("parent") || base.startsWith("sibling") || base.startsWith("child")
                || base.startsWith("grand") || base.startsWith("great");
    }

    /** For wider relatives the qualifier goes last: "Paternal aunt (step)". */
    private static String withLineageSuffix(String base, Lineage lineage) {
        return switch (lineage) {
            case STEP -> base + " (step)";
            case ADOPTIVE -> base + " (adoptive)";
            default -> base;
        };
    }

    private static String sided(Side side, String base) {
        if (side == null) {
            return base;
        }
        return (side == Side.PATERNAL ? "paternal " : "maternal ") + base;
    }

    static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
    }
}
