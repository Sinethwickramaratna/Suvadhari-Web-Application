package com.suvadhari.familyapi.derivation;

import java.util.List;
import java.util.UUID;

/**
 * One relative of the root member, as seen from the root.
 *
 * @param memberId        the relative
 * @param kinship         what kind of relative
 * @param label           e.g. "Paternal grandmother", "First cousin once removed", "Former wife"
 * @param lineage         how the connection runs: biological, adoptive, step, guardian, marriage
 * @param side            paternal / maternal for relatives two or more generations up; else null
 * @param generationsUp   generations from the root up to the closest common ancestor
 * @param generationsDown generations from that ancestor down to the relative
 * @param derived         false = a stored connection to the root; true = worked out from others
 * @param hereditary      biological descent line: relevant to hereditary-risk workflows
 * @param degree          civil degree of kinship (up + down) for descent lines, null otherwise
 * @param via             the members between the root and the relative, in order
 */
public record DerivedRelative(
        UUID memberId,
        Kinship kinship,
        String label,
        Lineage lineage,
        Side side,
        int generationsUp,
        int generationsDown,
        boolean derived,
        boolean hereditary,
        Integer degree,
        List<UUID> via) {

    /** Generation relative to the root: negative = older, positive = younger. */
    public int generationOffset() {
        return generationsDown - generationsUp;
    }
}
