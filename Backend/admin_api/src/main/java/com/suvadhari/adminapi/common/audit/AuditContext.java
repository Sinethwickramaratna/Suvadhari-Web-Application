package com.suvadhari.adminapi.common.audit;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Lets code that runs without a signed-in caller say who it is acting for, so the
 * created_by / updated_by audit columns are still filled in. Example: when a sign-up is
 * verified, the new account's rows are written "as" the new user (self-registration).
 */
public final class AuditContext {

    private static final ThreadLocal<UUID> ACTING_USER = new ThreadLocal<>();

    private AuditContext() {
    }

    public static <T> T runAs(UUID userId, Supplier<T> work) {
        UUID previous = ACTING_USER.get();
        ACTING_USER.set(userId);
        try {
            return work.get();
        } finally {
            if (previous == null) {
                ACTING_USER.remove();
            } else {
                ACTING_USER.set(previous);
            }
        }
    }

    static Optional<UUID> actingUser() {
        return Optional.ofNullable(ACTING_USER.get());
    }
}
