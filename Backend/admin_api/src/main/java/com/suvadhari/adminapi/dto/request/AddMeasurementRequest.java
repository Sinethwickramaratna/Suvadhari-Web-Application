package com.suvadhari.adminapi.dto.request;

import java.time.Instant;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Positive;

/** A new weight and/or height reading. {@code measuredAt} defaults to now. */
public record AddMeasurementRequest(
        @Positive(message = "Weight must be a positive number") @DecimalMax(value = "500", message = "Please check the weight (kg)")
        Double weight,
        @Positive(message = "Height must be a positive number") @DecimalMax(value = "300", message = "Please check the height (cm)")
        Double height,
        Instant measuredAt) {
}
