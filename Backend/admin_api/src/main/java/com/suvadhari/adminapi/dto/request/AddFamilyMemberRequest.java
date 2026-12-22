package com.suvadhari.adminapi.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddFamilyMemberRequest(
        @NotBlank(message = "Please select a family member") @Size(max = 13) String patientId,
        @NotBlank(message = "Please choose a relationship") @Size(max = 30) String relationship) {
}
