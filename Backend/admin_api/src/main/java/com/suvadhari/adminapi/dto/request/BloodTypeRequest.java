package com.suvadhari.adminapi.dto.request;

import com.suvadhari.adminapi.model.BloodTypes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record BloodTypeRequest(
        @NotBlank(message = "Please choose a blood type")
        @Pattern(regexp = BloodTypes.REGEX, message = BloodTypes.MESSAGE) String bloodType) {
}
