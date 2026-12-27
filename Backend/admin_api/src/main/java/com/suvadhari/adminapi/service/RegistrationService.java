package com.suvadhari.adminapi.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

import com.suvadhari.adminapi.common.audit.AuditContext;
import com.suvadhari.adminapi.common.crypto.NationalIdCipher;
import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.config.AppProperties;
import com.suvadhari.adminapi.dto.request.RegisterRequest;
import com.suvadhari.adminapi.entity.postgresql.DoctorHospital;
import com.suvadhari.adminapi.entity.postgresql.DoctorProfile;
import com.suvadhari.adminapi.entity.postgresql.Hospital;
import com.suvadhari.adminapi.entity.postgresql.HospitalStaffProfile;
import com.suvadhari.adminapi.entity.postgresql.PatientProfile;
import com.suvadhari.adminapi.entity.postgresql.PendingRegistration;
import com.suvadhari.adminapi.entity.postgresql.User;
import com.suvadhari.adminapi.entity.postgresql.UserAuth;
import com.suvadhari.adminapi.entity.postgresql.UserRole;
import com.suvadhari.adminapi.model.BloodTypes;
import com.suvadhari.adminapi.model.ProfileDetails;
import com.suvadhari.adminapi.model.Role;
import com.suvadhari.adminapi.model.VerificationPurpose;
import com.suvadhari.adminapi.repository.DoctorHospitalRepository;
import com.suvadhari.adminapi.repository.DoctorProfileRepository;
import com.suvadhari.adminapi.repository.HospitalStaffProfileRepository;
import com.suvadhari.adminapi.repository.PatientProfileRepository;
import com.suvadhari.adminapi.repository.PendingRegistrationRepository;
import com.suvadhari.adminapi.repository.RoleRepository;
import com.suvadhari.adminapi.repository.UserAuthRepository;
import com.suvadhari.adminapi.repository.UserRepository;
import com.suvadhari.adminapi.repository.UserRoleRepository;
import com.suvadhari.adminapi.service.PatientObservationService.NewEntry;
import com.suvadhari.adminapi.user.AccountRules;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import tools.jackson.databind.json.JsonMapper;

/**
 * Two-step sign-up:
 * <ol>
 *   <li>{@link #register}: validate, park the data in pending_registrations, e-mail a code.</li>
 *   <li>{@link #verify}: check the code, then in one PostgreSQL transaction create users,
 *       user_auth, user_roles and the role profile (patient_profiles; doctor_profiles +
 *       doctor_hospitals; hospital_staff_profiles), plus the MongoDB document for the role
 *       (patient_observations or pharmacy_profiles).</li>
 * </ol>
 * Uniqueness is checked at both steps; the database constraints are the final guard.
 * The new rows are audited as created by the new user (self-registration).
 */
@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);
    /** Patient IDs use the registration date in Sri Lanka. */
    static final ZoneId SRI_LANKA = ZoneId.of("Asia/Colombo");
    private static final LocalDate EARLIEST_BIRTH_DATE = LocalDate.of(1900, 1, 1);

    private final UserRepository users;
    private final UserAuthRepository userAuths;
    private final RoleRepository roles;
    private final UserRoleRepository userRoles;
    private final PatientProfileRepository patients;
    private final DoctorProfileRepository doctors;
    private final DoctorHospitalRepository doctorHospitals;
    private final HospitalStaffProfileRepository staffProfiles;
    private final PendingRegistrationRepository pendingRegistrations;
    private final VerificationCodeService codes;
    private final ReferenceDataService referenceData;
    private final PatientIdGenerator patientIds;
    private final PatientObservationService observations;
    private final PharmacyProfileService pharmacies;
    private final NationalIdCipher nationalIdCipher;
    private final MailService mail;
    private final PasswordEncoder passwordEncoder;
    private final JsonMapper json;
    private final TransactionTemplate tx;
    private final AppProperties properties;
    private final Clock clock;

    public RegistrationService(UserRepository users, UserAuthRepository userAuths, RoleRepository roles,
                               UserRoleRepository userRoles, PatientProfileRepository patients,
                               DoctorProfileRepository doctors, DoctorHospitalRepository doctorHospitals,
                               HospitalStaffProfileRepository staffProfiles,
                               PendingRegistrationRepository pendingRegistrations, VerificationCodeService codes,
                               ReferenceDataService referenceData, PatientIdGenerator patientIds,
                               PatientObservationService observations, PharmacyProfileService pharmacies,
                               NationalIdCipher nationalIdCipher, MailService mail, PasswordEncoder passwordEncoder,
                               JsonMapper json, TransactionTemplate tx, AppProperties properties, Clock clock) {
        this.users = users;
        this.userAuths = userAuths;
        this.roles = roles;
        this.userRoles = userRoles;
        this.patients = patients;
        this.doctors = doctors;
        this.doctorHospitals = doctorHospitals;
        this.staffProfiles = staffProfiles;
        this.pendingRegistrations = pendingRegistrations;
        this.codes = codes;
        this.referenceData = referenceData;
        this.patientIds = patientIds;
        this.observations = observations;
        this.pharmacies = pharmacies;
        this.nationalIdCipher = nationalIdCipher;
        this.mail = mail;
        this.passwordEncoder = passwordEncoder;
        this.json = json;
        this.tx = tx;
        this.properties = properties;
        this.clock = clock;
    }

    // ---------------------------------------------------------------------------------
    // Step 1
    // ---------------------------------------------------------------------------------

    /** A sign-up waiting for its code. The id is a secret known only to the person signing up. */
    public record StartedRegistration(UUID registrationId, String email) {
    }

    public StartedRegistration register(RegisterRequest request) {
        String username = AccountRules.normalizeUsername(request.username());
        String email = AccountRules.normalizeEmail(request.email());
        ProfileDetails details = toProfileDetails(request);
        validate(request.role(), details);
        ensureAvailable(username, email);
        ensureRoleIdentifiersAvailable(request.role(), details);

        String passwordHash = passwordEncoder.encode(request.password());
        String profileJson = json.writeValueAsString(details);

        PendingRegistration pending = new PendingRegistration(username, email, passwordHash, request.role(), profileJson,
                clock.instant().plus(properties.verification().pendingRegistrationTtl()));
        String code = inTransaction(() -> {
            pendingRegistrations.deleteByEmail(email);
            pendingRegistrations.save(pending);
            return codes.issue(email, VerificationPurpose.REGISTRATION, properties.verification().registrationCodeTtl());
        });

        mail.sendRegistrationCode(email, details.firstName(), request.role().displayName(), code);
        log.info("Registration started for {} as {}", username, request.role());
        return new StartedRegistration(pending.getId(), email);
    }

    /**
     * Corrects the e-mail of a sign-up that is not verified yet and sends a new code there; the old
     * code stops working. Looked up by registration id, not by e-mail: otherwise anyone who knows the
     * address could redirect someone else's sign-up to themselves.
     */
    public StartedRegistration changeEmail(UUID registrationId, String rawNewEmail) {
        String newEmail = AccountRules.normalizeEmail(rawNewEmail);
        return inTransaction(() -> {
            PendingRegistration pending = pendingRegistrations.findById(registrationId)
                    .filter(p -> p.getExpiresAt().isAfter(clock.instant()))
                    .orElseThrow(() -> ApiException.badRequest("Your registration has expired. Please register again."));
            ensureAvailable(pending.getUsername(), newEmail);

            String oldEmail = pending.getEmail();
            if (!oldEmail.equals(newEmail)) {
                pendingRegistrations.deleteByEmail(newEmail); // same rule as register: the latest sign-up wins
                codes.consume(oldEmail, VerificationPurpose.REGISTRATION);
            }
            pending.changeEmail(newEmail,
                    clock.instant().plus(properties.verification().pendingRegistrationTtl()));
            pendingRegistrations.saveAndFlush(pending);
            String code = codes.issue(newEmail, VerificationPurpose.REGISTRATION,
                    properties.verification().registrationCodeTtl());

            // Inside the transaction on purpose: if the e-mail can't be sent, the old address and code stay valid.
            ProfileDetails details = json.readValue(pending.getProfileData(), ProfileDetails.class);
            mail.sendRegistrationCode(newEmail, details.firstName(), pending.getRole().displayName(), code);
            log.info("Registration e-mail changed for {}", pending.getUsername());
            return new StartedRegistration(pending.getId(), newEmail);
        });
    }

    // ---------------------------------------------------------------------------------
    // Step 2
    // ---------------------------------------------------------------------------------

    /** Creates the account once the e-mailed code is confirmed. Returns the new user id. */
    public UUID verify(String rawEmail, String code) {
        String email = AccountRules.normalizeEmail(rawEmail);
        PendingRegistration pending = pendingRegistrations.findByEmail(email)
                .orElseThrow(() -> ApiException.badRequest(
                        "We couldn't find a pending registration for this email. Please register again."));
        if (!pending.getExpiresAt().isAfter(clock.instant())) {
            inTransaction(() -> {
                pendingRegistrations.deleteByEmail(email);
                return null;
            });
            throw ApiException.badRequest("Your registration has expired. Please register again.");
        }

        codes.check(email, VerificationPurpose.REGISTRATION, code);

        ProfileDetails details = json.readValue(pending.getProfileData(), ProfileDetails.class);
        Role role = pending.getRole();
        UUID userId = UUID.randomUUID();

        String profileId = AuditContext.runAs(userId, () -> inTransaction(() -> {
            ensureAvailable(pending.getUsername(), email);
            ensureRoleIdentifiersAvailable(role, details);
            Instant now = clock.instant();

            users.save(new User(userId, details.firstName(), details.lastName(), details.legalFullName(), email,
                    details.phoneNumber(), details.gender(), details.dateOfBirth(), details.residentialAddress(),
                    details.provinceId(), details.districtId(), details.nationalIdEncrypted()));
            userAuths.save(new UserAuth(userId, pending.getUsername(), pending.getPasswordHash()));
            UUID roleId = roles.findByName(role.name())
                    .orElseThrow(() -> new IllegalStateException("Role " + role + " missing from the roles table"))
                    .getId();
            userRoles.save(new UserRole(userId, roleId, now));
            users.flush();

            String id = createRoleProfile(role, userId, details, now);

            pendingRegistrations.delete(pending);
            codes.consume(email, VerificationPurpose.REGISTRATION);
            return id;
        }));

        log.info("Account created: {} ({}) as {}, profile {}", pending.getUsername(), userId, role, profileId);
        return userId;
    }

    /** Writes the role's profile rows; MongoDB writes come last and are undone if the commit fails. */
    private String createRoleProfile(Role role, UUID userId, ProfileDetails details, Instant now) {
        return switch (role) {
            case PATIENT -> {
                ProfileDetails.Patient patient = details.patient();
                LocalDate registeredOn = LocalDate.ofInstant(now, SRI_LANKA);
                String patientId = patientIds.generate(details.firstName(), details.lastName(),
                        details.dateOfBirth(), registeredOn);
                patients.saveAndFlush(new PatientProfile(patientId, userId));

                List<NewEntry> entries = referenceData.resolveEntries(patient.medicalEntries());
                onRollback(() -> observations.delete(patientId));
                observations.createForNewPatient(patientId, userId, patient.weightKg(), patient.heightCm(),
                        patient.bloodType(), entries);
                yield patientId;
            }
            case DOCTOR -> {
                ProfileDetails.Doctor doctor = details.doctor();
                DoctorProfile profile = doctors.saveAndFlush(new DoctorProfile(userId, doctor.medicalLicenseId(),
                        doctor.specialityId(), doctor.currentPosition()));
                LocalDate startDate = LocalDate.ofInstant(now, SRI_LANKA);
                List<DoctorHospital> links = referenceData.requireHospitals(doctor.hospitalIds()).stream()
                        .map(Hospital::getId)
                        .map(hospitalId -> new DoctorHospital(profile.getId(), hospitalId, doctor.currentPosition(),
                                null, startDate))
                        .toList();
                doctorHospitals.saveAll(links);
                yield profile.getId().toString();
            }
            case ADMIN -> {
                ProfileDetails.Staff staff = details.staff();
                HospitalStaffProfile profile = staffProfiles.save(new HospitalStaffProfile(userId, staff.staffId(),
                        staff.hospitalId(), staff.hospitalRoleId()));
                yield profile.getId().toString();
            }
            case PHARMACY -> {
                ProfileDetails.Pharmacy pharmacy = details.pharmacy();
                onRollback(() -> pharmacies.delete(userId));
                pharmacies.create(userId, pharmacy.pharmacyName(), pharmacy.pharmacyLicenseNumber());
                yield userId.toString();
            }
        };
    }

    // ---------------------------------------------------------------------------------
    // Validation
    // ---------------------------------------------------------------------------------

    private void validate(Role role, ProfileDetails d) {
        if (d.dateOfBirth().isBefore(EARLIEST_BIRTH_DATE)) {
            throw ApiException.badRequest("Please enter a valid date of birth");
        }
        referenceData.requireDistrictInProvince(d.provinceId(), d.districtId());

        List<String> missing = new ArrayList<>();
        switch (role) {
            case PATIENT -> referenceData.resolveEntries(d.patient().medicalEntries());
            case DOCTOR -> {
                ProfileDetails.Doctor doctor = d.doctor();
                if (doctor.medicalLicenseId() == null) missing.add("medical license number");
                if (doctor.specialityId() == null) missing.add("speciality");
                if (doctor.currentPosition() == null) missing.add("current position");
                if (doctor.hospitalIds().isEmpty()) missing.add("hospital(s) you work at");
                requireNothingMissing(missing);
                referenceData.requireSpeciality(doctor.specialityId());
                referenceData.requireHospitals(doctor.hospitalIds());
            }
            case ADMIN -> {
                ProfileDetails.Staff staff = d.staff();
                if (staff.hospitalId() == null) missing.add("hospital");
                if (staff.staffId() == null) missing.add("staff ID");
                if (staff.hospitalRoleId() == null) missing.add("role in the hospital");
                requireNothingMissing(missing);
                referenceData.requireHospitals(List.of(staff.hospitalId()));
                referenceData.requireHospitalRole(staff.hospitalRoleId());
            }
            case PHARMACY -> {
                ProfileDetails.Pharmacy pharmacy = d.pharmacy();
                if (pharmacy.pharmacyName() == null) missing.add("pharmacy name");
                if (pharmacy.pharmacyLicenseNumber() == null) missing.add("pharmacy license number");
                requireNothingMissing(missing);
            }
        }
    }

    private static void requireNothingMissing(List<String> missing) {
        if (!missing.isEmpty()) {
            throw ApiException.badRequest("Please provide your " + String.join(", ", missing) + ".");
        }
    }

    private void ensureAvailable(String username, String email) {
        if (userAuths.existsByUsername(username)) {
            throw ApiException.conflict("This username is already taken. Please choose another one.");
        }
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists. Try logging in instead.");
        }
    }

    private void ensureRoleIdentifiersAvailable(Role role, ProfileDetails d) {
        switch (role) {
            case DOCTOR -> {
                if (doctors.existsByMedicalLicenseId(d.doctor().medicalLicenseId())) {
                    throw ApiException.conflict("A doctor with this medical license number is already registered.");
                }
            }
            case ADMIN -> {
                if (staffProfiles.existsByHospitalIdAndStaffId(d.staff().hospitalId(), d.staff().staffId())) {
                    throw ApiException.conflict("This staff ID is already registered at the selected hospital.");
                }
            }
            case PHARMACY -> {
                if (pharmacies.isLicenseTaken(d.pharmacy().pharmacyLicenseNumber())) {
                    throw ApiException.conflict("A pharmacy with this license number is already registered.");
                }
            }
            case PATIENT -> {
                // nothing role-specific is unique
            }
        }
    }

    // ---------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------

    /** Request → stored form: trimmed, role sections only for the chosen role, NIC encrypted. */
    private ProfileDetails toProfileDetails(RegisterRequest r) {
        Role role = r.role();
        ProfileDetails.Patient patient = role != Role.PATIENT ? null : new ProfileDetails.Patient(
                r.weight(), r.height(), BloodTypes.normalize(r.bloodType()),
                r.medicalEntries() == null ? List.of() : r.medicalEntries().stream()
                        .map(e -> new ProfileDetails.MedicalEntry(e.kind(), e.typeId(), e.name().trim()))
                        .toList());
        ProfileDetails.Doctor doctor = role != Role.DOCTOR ? null : new ProfileDetails.Doctor(
                trim(r.medicalLicenseId()), r.specialityId(), trim(r.currentPosition()),
                r.hospitalIds() == null ? List.of() : r.hospitalIds().stream().distinct().toList());
        ProfileDetails.Staff staff = role != Role.ADMIN ? null : new ProfileDetails.Staff(
                r.hospitalId(), trim(r.staffId()), r.hospitalRoleId());
        ProfileDetails.Pharmacy pharmacy = role != Role.PHARMACY ? null : new ProfileDetails.Pharmacy(
                trim(r.pharmacyName()), trim(r.pharmacyLicenseNumber()));

        return new ProfileDetails(
                r.firstName().trim(), r.lastName().trim(), r.legalFullName().trim(), r.phoneNumber().trim(),
                r.gender(), r.dateOfBirth(),
                nationalIdCipher.encrypt(r.nationalId().trim().toUpperCase(Locale.ROOT)),
                r.residentialAddress().trim(), r.provinceId(), r.districtId(),
                patient, doctor, staff, pharmacy);
    }

    /** MongoDB is not part of the PostgreSQL transaction: undo the document if the commit fails. */
    private static void onRollback(Runnable compensation) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    compensation.run();
                }
            }
        });
    }

    private static String trim(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private <T> T inTransaction(Supplier<T> work) {
        return tx.execute(status -> work.get());
    }
}
