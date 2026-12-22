package com.suvadhari.adminapi.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateHospitalRequest(
        @NotBlank(message = "Name is required") @Size(max = 200) String name,
        @NotBlank(message = "Address is required") @Size(max = 300) String address,
        @NotNull(message = "Province is required") Short provinceId,
        @NotNull(message = "District is required") Short districtId,
        @NotBlank(message = "Phone number is required") @Size(max = 30) String phoneNumber,
        @NotBlank(message = "Email is required") @Email(message = "Please enter a valid email address") @Size(max = 254)
        String email,
        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90", message = "Latitude must be between -90 and 90")
        @Digits(integer = 3, fraction = 6, message = "Latitude can have at most 6 decimal places")
        BigDecimal latitude,
        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180", message = "Longitude must be between -180 and 180")
        @Digits(integer = 3, fraction = 6, message = "Longitude can have at most 6 decimal places")
        BigDecimal longitude) {
}
