package com.suvadhari.adminapi.dto.request;

import java.util.UUID;

import com.suvadhari.adminapi.model.MedicalEntryKind;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** One allergy or medical condition: its kind, its category and its name. */
public record MedicalEntryRequest(
        @NotNull(message = "Choose whether this is an allergy or a medical condition") MedicalEntryKind kind,
        @NotNull(message = "Please choose a type") UUID typeId,
        @NotBlank(message = "Please enter the name of the allergy or condition") @Size(max = 150) String name) {
}
