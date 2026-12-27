package com.suvadhari.adminapi.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeRegistrationEmailRequest(
        @NotNull(message = "We couldn't find your registration. Please register again.") UUID registrationId,
        @NotBlank(message = "Email is required") @Email(message = "Please enter a valid email address")
        @Size(max = 254) String newEmail) {
}
