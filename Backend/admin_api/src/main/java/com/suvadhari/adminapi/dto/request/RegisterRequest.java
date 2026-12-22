package com.suvadhari.adminapi.dto.request;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.suvadhari.adminapi.model.Gender;
import com.suvadhari.adminapi.model.Role;
import com.suvadhari.adminapi.user.AccountRules;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * The sign-up form. Common fields are required for every role; the role sections are
 * checked by RegistrationService for the chosen role only.
 */
public record RegisterRequest(
        @NotNull(message = "Please select a role") Role role,
        @NotBlank(message = "Please choose a username")
        @Pattern(regexp = AccountRules.USERNAME_REGEX, message = AccountRules.USERNAME_MESSAGE)
        String username,
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        @Size(max = 254) String email,
        @NotBlank(message = "Please enter a password")
        @Size(max = AccountRules.PASSWORD_MAX_LENGTH, message = "Password must be at most 72 characters")
        @Pattern(regexp = AccountRules.PASSWORD_REGEX, message = AccountRules.PASSWORD_MESSAGE)
        String password,

        // --- the person (users table) ---
        @NotBlank(message = "First name is required") @Size(max = 100) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 100) String lastName,
        @NotBlank(message = "Full legal name is required") @Size(max = 200) String legalFullName,
        @NotBlank(message = "Phone number is required") @Size(max = 30)
        @Pattern(regexp = "^\\+?[0-9 ()-]{7,30}$", message = "Please enter a valid phone number")
        String phoneNumber,
        @NotNull(message = "Please select a gender") Gender gender,
        @NotNull(message = "Date of birth is required") @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,
        @NotBlank(message = "NIC number is required")
        @Pattern(regexp = "^\\s*([0-9]{9}[VvXx]|[0-9]{12})\\s*$",
                message = "Enter a valid NIC number: 9 digits followed by V or X, or 12 digits")
        String nationalId,
        @NotBlank(message = "Address is required") @Size(max = 300) String residentialAddress,
        @NotNull(message = "Province is required") Short provinceId,
        @NotNull(message = "District is required") Short districtId,

        // --- patient ---
        @Positive(message = "Weight must be a positive number") @DecimalMax(value = "500", message = "Please check the weight (kg)")
        Double weight,
        @Positive(message = "Height must be a positive number") @DecimalMax(value = "300", message = "Please check the height (cm)")
        Double height,
        @Pattern(regexp = "^(?i)((A|B|AB|O)[+-])?$", message = "Blood type must be one of A+, A-, B+, B-, AB+, AB-, O+ or O-")
        String bloodType,
        @Size(max = 50, message = "You can add at most 50 allergies and conditions at sign-up")
        List<@Valid @NotNull MedicalEntryRequest> medicalEntries,

        // --- doctor ---
        @Size(max = 50) String medicalLicenseId,
        UUID specialityId,
        @Size(max = 100) String currentPosition,
        @Size(max = 20, message = "You can choose at most 20 hospitals") List<@NotNull UUID> hospitalIds,

        // --- hospital staff (ADMIN) ---
        UUID hospitalId,
        @Size(max = 50) String staffId,
        UUID hospitalRoleId,

        // --- pharmacy ---
        @Size(max = 150) String pharmacyName,
        @Size(max = 50) String pharmacyLicenseNumber) {
}
