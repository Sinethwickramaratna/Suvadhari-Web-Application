package com.suvadhari.adminapi.dto.response;

import java.util.UUID;

/**
 * {@code registrationId} is a secret only the person signing up receives: it lets them correct
 * the e-mail address before verifying. Do not log it.
 */
public record RegistrationStartedResponse(String message, String email, UUID registrationId) {
}
