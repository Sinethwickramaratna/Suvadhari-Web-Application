package com.suvadhari.adminapi.model;

import java.time.Instant;
import java.util.UUID;

/** One line of the admin account list. {@code roleName} is null if the user has no active role. */
public record AccountRow(UUID userId, String username, String email, String firstName, String lastName,
                         UserStatus status, String roleName, Instant createdAt) {
}
