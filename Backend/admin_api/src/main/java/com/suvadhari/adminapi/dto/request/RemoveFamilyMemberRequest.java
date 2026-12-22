package com.suvadhari.adminapi.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RemoveFamilyMemberRequest(
        @NotBlank(message = "Patient ID is required") @Size(max = 13) String patientId) {
}
