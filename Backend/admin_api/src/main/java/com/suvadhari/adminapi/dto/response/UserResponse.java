package com.suvadhari.adminapi.dto.response;

import java.util.UUID;

import com.suvadhari.adminapi.model.Account;
import com.suvadhari.adminapi.model.Role;

/**
 * The signed-in user (never includes credentials or token data). {@code profileId} is the
 * role profile: patient ID, doctor_id, staff_profile_id, or the user id for a pharmacy.
 */
public record UserResponse(
        UUID id,
        String username,
        String email,
        Role role,
        String firstName,
        String lastName,
        String profileId,
        Boolean isFirstLogin) {

    public static UserResponse from(Account a) {
        return new UserResponse(a.userId(), a.username(), a.email(), a.role(), a.firstName(), a.lastName(),
                a.profileId(), null);
    }

    public static UserResponse from(Account a, boolean isFirstLogin) {
        return new UserResponse(a.userId(), a.username(), a.email(), a.role(), a.firstName(), a.lastName(),
                a.profileId(), isFirstLogin);
    }
}
