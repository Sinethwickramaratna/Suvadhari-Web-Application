package com.suvadhari.adminapi.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** One login for every role: {@code identifier} is the username or the e-mail address. */
public record LoginRequest(
        @NotBlank(message = "Please enter your username or email") @Size(max = 254) String identifier,
        @NotBlank(message = "Please enter your password") @Size(max = 200) String password,
        boolean rememberMe) {
}
