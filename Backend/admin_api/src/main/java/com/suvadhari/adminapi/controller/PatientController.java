package com.suvadhari.adminapi.controller;

import java.util.List;
import java.util.UUID;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.dto.request.AddFamilyMemberRequest;
import com.suvadhari.adminapi.dto.request.AddMeasurementRequest;
import com.suvadhari.adminapi.dto.request.BloodTypeRequest;
import com.suvadhari.adminapi.dto.request.MedicalEntryRequest;
import com.suvadhari.adminapi.dto.request.RemoveFamilyMemberRequest;
import com.suvadhari.adminapi.dto.response.DashboardResponse;
import com.suvadhari.adminapi.dto.response.FamilyMemberView;
import com.suvadhari.adminapi.dto.response.MessageResponse;
import com.suvadhari.adminapi.dto.response.ObservationsResponse;
import com.suvadhari.adminapi.dto.response.PatientSearchResult;
import com.suvadhari.adminapi.security.CurrentUser;
import com.suvadhari.adminapi.service.AccountService;
import com.suvadhari.adminapi.service.PatientService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Patient portal API. Every endpoint requires the PATIENT role (see SecurityConfig) and acts
 * on the caller's own patient record.
 *
 * <pre>
 * GET    /api/patient/dashboard
 * GET    /api/patient/observations
 * POST   /api/patient/observations/measurements     {weight?, height?, measuredAt?}
 * PUT    /api/patient/observations/blood-type       {bloodType}
 * POST   /api/patient/observations/entries          {kind, typeId, name}
 * DELETE /api/patient/observations/entries/{entryId}
 * GET    /api/patient/family/search?query=
 * GET    /api/patient/family/list
 * POST   /api/patient/family/add                    {patientId, relationship}
 * POST   /api/patient/family/remove                 {patientId}
 * </pre>
 */
@RestController
@RequestMapping("/api/patient")
public class PatientController {

    private final PatientService patients;
    private final AccountService accounts;

    public PatientController(PatientService patients, AccountService accounts) {
        this.patients = patients;
        this.accounts = accounts;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = CurrentUser.id(jwt);
        return new DashboardResponse("Welcome to your dashboard", patients.dashboard(patientId(userId), userId));
    }

    // --- observations ----------------------------------------------------------------------

    @GetMapping("/observations")
    public ObservationsResponse observations(@AuthenticationPrincipal Jwt jwt) {
        return patients.observations(patientId(CurrentUser.id(jwt)));
    }

    @PostMapping("/observations/measurements")
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationsResponse addMeasurements(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody AddMeasurementRequest request) {
        UUID userId = CurrentUser.id(jwt);
        return patients.addMeasurements(patientId(userId), userId, request);
    }

    @PutMapping("/observations/blood-type")
    public ObservationsResponse setBloodType(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BloodTypeRequest request) {
        UUID userId = CurrentUser.id(jwt);
        return patients.setBloodType(patientId(userId), userId, request.bloodType());
    }

    @PostMapping("/observations/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationsResponse addEntry(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MedicalEntryRequest request) {
        UUID userId = CurrentUser.id(jwt);
        return patients.addEntry(patientId(userId), userId, request);
    }

    @DeleteMapping("/observations/entries/{entryId}")
    public ObservationsResponse removeEntry(@AuthenticationPrincipal Jwt jwt, @PathVariable String entryId) {
        return patients.removeEntry(patientId(CurrentUser.id(jwt)), entryId);
    }

    // --- family ------------------------------------------------------------------------------

    @GetMapping("/family/search")
    public List<PatientSearchResult> search(@AuthenticationPrincipal Jwt jwt, @RequestParam("query") String query) {
        if (query.isBlank()) {
            throw ApiException.badRequest("Search query is required");
        }
        if (query.length() > 100) {
            throw ApiException.badRequest("Search query is too long");
        }
        return patients.search(query, patientId(CurrentUser.id(jwt)));
    }

    @GetMapping("/family/list")
    public List<FamilyMemberView> list(@AuthenticationPrincipal Jwt jwt) {
        return patients.listFamilyMembers(patientId(CurrentUser.id(jwt)));
    }

    @PostMapping("/family/add")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddFamilyMemberRequest request) {
        patients.addFamilyMember(patientId(CurrentUser.id(jwt)), request.patientId(), request.relationship());
        return new MessageResponse("Family member added successfully");
    }

    @PostMapping("/family/remove")
    public MessageResponse remove(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RemoveFamilyMemberRequest request) {
        patients.removeFamilyMember(patientId(CurrentUser.id(jwt)), request.patientId());
        return new MessageResponse("Family member removed");
    }

    /** The token carries the user id; the patient ID comes from patient_profiles. */
    private String patientId(UUID userId) {
        return accounts.requirePatientId(userId);
    }
}
