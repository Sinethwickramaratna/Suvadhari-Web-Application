package com.suvadhari.adminapi.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.adminapi.model.AccountRow;
import com.suvadhari.adminapi.model.UserStatus;

/** Admin view of an account (never includes credentials, national ID or token data). */
public record AccountSummary(UUID id, String username, String email, String firstName, String lastName, String role,
                             UserStatus status, Instant createdAt) {

    public static AccountSummary from(AccountRow row) {
        return new AccountSummary(row.userId(), row.username(), row.email(), row.firstName(), row.lastName(),
                row.roleName(), row.status(), row.createdAt());
    }
}
