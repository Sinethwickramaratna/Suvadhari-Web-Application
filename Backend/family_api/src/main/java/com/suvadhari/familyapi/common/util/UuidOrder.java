package com.suvadhari.familyapi.common.util;

import java.util.UUID;

/**
 * UUID ordering that matches PostgreSQL's (unsigned, byte by byte). {@link UUID#compareTo} compares
 * signed longs and disagrees with the database for about half of all values, which would break the
 * {@code member_a_id < member_b_id} rule for symmetric relationships.
 */
public final class UuidOrder {

    private UuidOrder() {
    }

    public static int compare(UUID a, UUID b) {
        int high = Long.compareUnsigned(a.getMostSignificantBits(), b.getMostSignificantBits());
        return high != 0 ? high : Long.compareUnsigned(a.getLeastSignificantBits(), b.getLeastSignificantBits());
    }

    public static boolean isBefore(UUID a, UUID b) {
        return compare(a, b) < 0;
    }
}
