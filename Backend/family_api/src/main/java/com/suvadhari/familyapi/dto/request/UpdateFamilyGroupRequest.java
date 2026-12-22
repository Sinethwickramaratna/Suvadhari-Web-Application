package com.suvadhari.familyapi.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateFamilyGroupRequest(
        @NotBlank(message = "Please give the family network a name")
        @Size(max = 120, message = "The family name can be at most 120 characters") String familyName,
        @Size(max = 500, message = "The description can be at most 500 characters") String description) {
}
