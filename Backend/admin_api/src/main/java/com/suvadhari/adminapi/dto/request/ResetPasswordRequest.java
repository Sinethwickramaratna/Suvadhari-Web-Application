package com.suvadhari.adminapi.dto.request;

import com.suvadhari.adminapi.user.AccountRules;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "Email is required") @Email(message = "Please enter a valid email address") String email,
        @NotBlank(message = "Please enter the 6-digit code") @Pattern(regexp = "^\\d{6}$", message = "The code must be 6 digits") String code,
        @NotBlank(message = "Please enter a new password")
        @Size(max = AccountRules.PASSWORD_MAX_LENGTH, message = "Password must be at most 72 characters")
        @Pattern(regexp = AccountRules.PASSWORD_REGEX, message = AccountRules.PASSWORD_MESSAGE) String newPassword) {
}
