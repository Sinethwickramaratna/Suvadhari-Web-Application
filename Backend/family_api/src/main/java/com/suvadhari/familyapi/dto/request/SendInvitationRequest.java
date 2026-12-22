package com.suvadhari.familyapi.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Invites the patient with {@code patientId} to confirm they are {@code familyMemberId}. */
public record SendInvitationRequest(
        @NotNull(message = "Please choose the family member to link") UUID familyMemberId,
        @NotBlank(message = "Patient ID is required")
        @Pattern(regexp = "^[A-Za-z]{2}[0-9]{10}[Pp]$", message = "Patient IDs look like AP1995519001P")
        String patientId) {
}
