package com.suvadhari.adminapi.model;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Everything from the sign-up form except the credentials, held (as JSON) in
 * pending_registrations until the e-mail is verified. The national ID is already encrypted.
 */
public record ProfileDetails(
        String firstName,
        String lastName,
        String legalFullName,
        String phoneNumber,
        Gender gender,
        LocalDate dateOfBirth,
        String nationalIdEncrypted,
        String residentialAddress,
        Short provinceId,
        Short districtId,
        Patient patient,
        Doctor doctor,
        Staff staff,
        Pharmacy pharmacy) {

    public record Patient(Double weightKg, Double heightCm, String bloodType, List<MedicalEntry> medicalEntries) {
    }

    public record MedicalEntry(MedicalEntryKind kind, UUID typeId, String name) {
    }

    public record Doctor(String medicalLicenseId, UUID specialityId, String currentPosition, List<UUID> hospitalIds) {
    }

    public record Staff(UUID hospitalId, String staffId, UUID hospitalRoleId) {
    }

    public record Pharmacy(String pharmacyName, String pharmacyLicenseNumber) {
    }
}
