package com.suvadhari.adminapi.model;

import java.util.UUID;

/**
 * The signed-in user as the API sees it: who they are, their role, and the id of their
 * role profile (patient_id, doctor_id, staff_profile_id, or the user id for a pharmacy).
 */
public record Account(UUID userId, String username, String email, Role role, String firstName, String lastName,
                      String profileId) {
}
