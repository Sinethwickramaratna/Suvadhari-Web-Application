package com.suvadhari.adminapi.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyCodeRequest(
        @NotBlank(message = "Email is required") @Email(message = "Please enter a valid email address") String email,
        @NotBlank(message = "Please enter the 6-digit code") @Pattern(regexp = "^\\d{6}$", message = "The code must be 6 digits") String code) {
}
