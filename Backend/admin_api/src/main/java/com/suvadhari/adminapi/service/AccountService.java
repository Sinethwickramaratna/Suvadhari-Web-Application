package com.suvadhari.adminapi.service;

import java.util.List;
import java.util.UUID;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.entity.postgresql.HospitalStaffProfile;
import com.suvadhari.adminapi.entity.postgresql.PatientProfile;
import com.suvadhari.adminapi.entity.postgresql.User;
import com.suvadhari.adminapi.entity.postgresql.UserAuth;
import com.suvadhari.adminapi.model.Account;
import com.suvadhari.adminapi.model.AccountRow;
import com.suvadhari.adminapi.model.Role;
import com.suvadhari.adminapi.model.RoleAssignmentStatus;
import com.suvadhari.adminapi.repository.DoctorProfileRepository;
import com.suvadhari.adminapi.repository.HospitalStaffProfileRepository;
import com.suvadhari.adminapi.repository.PatientProfileRepository;
import com.suvadhari.adminapi.repository.UserAuthRepository;
import com.suvadhari.adminapi.repository.UserRepository;
import com.suvadhari.adminapi.repository.UserRoleRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Puts together the signed-in user's {@link Account}: identity, role (from user_roles) and role profile id. */
@Service
public class AccountService {

    static final String SESSION_EXPIRED = "Your session has expired. Please sign in again.";

    private final UserRepository users;
    private final UserAuthRepository userAuths;
    private final UserRoleRepository userRoles;
    private final PatientProfileRepository patients;
    private final DoctorProfileRepository doctors;
    private final HospitalStaffProfileRepository staff;

    public AccountService(UserRepository users, UserAuthRepository userAuths, UserRoleRepository userRoles,
                          PatientProfileRepository patients, DoctorProfileRepository doctors,
                          HospitalStaffProfileRepository staff) {
        this.users = users;
        this.userAuths = userAuths;
        this.userRoles = userRoles;
        this.patients = patients;
        this.doctors = doctors;
        this.staff = staff;
    }

    /** The account of an active user; 401 if the user no longer exists or is not active. */
    @Transactional(readOnly = true)
    public Account load(UUID userId) {
        User user = users.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> ApiException.unauthorized(SESSION_EXPIRED));
        UserAuth auth = userAuths.findByUserId(userId)
                .orElseThrow(() -> ApiException.unauthorized(SESSION_EXPIRED));
        return toAccount(user, auth);
    }

    /** Called inside the login / refresh transaction. */
    Account toAccount(User user, UserAuth auth) {
        Role role = activeRole(user.getId());
        return new Account(user.getId(), auth.getUsername(), user.getEmail(), role, user.getFirstName(),
                user.getLastName(), profileId(user.getId(), role));
    }

    /** The user's sign-in role: their oldest ACTIVE role assignment. */
    Role activeRole(UUID userId) {
        List<String> roles = userRoles.findRoleNames(userId, RoleAssignmentStatus.ACTIVE);
        if (roles.isEmpty()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has no active role. Please contact support.");
        }
        return Role.valueOf(roles.get(0));
    }

    /** patient_id of the signed-in patient. */
    @Transactional(readOnly = true)
    public String requirePatientId(UUID userId) {
        return patients.findByUserId(userId)
                .map(PatientProfile::getPatientId)
                .orElseThrow(() -> ApiException.notFound("Patient profile not found"));
    }

    @Transactional(readOnly = true)
    public List<AccountRow> listAccounts() {
        return users.findAllAccounts(RoleAssignmentStatus.ACTIVE);
    }

    private String profileId(UUID userId, Role role) {
        return switch (role) {
            case PATIENT -> patients.findByUserId(userId).map(PatientProfile::getPatientId).orElse(null);
            case DOCTOR -> doctors.findByUserId(userId).map(d -> d.getId().toString()).orElse(null);
            case ADMIN -> staff.findByUserIdOrderByCreatedAt(userId).stream().findFirst()
                    .map(HospitalStaffProfile::getId).map(UUID::toString).orElse(null);
            // The pharmacy profile document in MongoDB is keyed by the user id.
            case PHARMACY -> userId.toString();
        };
    }
}
