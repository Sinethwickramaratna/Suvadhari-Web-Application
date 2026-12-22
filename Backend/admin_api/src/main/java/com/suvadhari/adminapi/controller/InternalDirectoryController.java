package com.suvadhari.adminapi.controller;

import java.util.List;
import java.util.Locale;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.dto.request.DirectoryLookupRequest;
import com.suvadhari.adminapi.dto.response.DirectoryProfileResponse;
import com.suvadhari.adminapi.repository.PatientProfileRepository;

import jakarta.validation.Valid;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only patient directory for other Suvadhari services (family_api), authenticated with
 * {@code X-Internal-Api-Key} (see InternalApiKeyFilter). Never routed by the public gateway.
 *
 * <pre>
 * POST /internal/directory/users/lookup        {userIds: [...]}   -> [profile]  (unknown ids left out)
 * GET  /internal/directory/patients/{patientId}                   -> profile | 404
 * </pre>
 */
@RestController
@RequestMapping("/internal/directory")
public class InternalDirectoryController {

    private final PatientProfileRepository patients;

    public InternalDirectoryController(PatientProfileRepository patients) {
        this.patients = patients;
    }

    @PostMapping("/users/lookup")
    @Transactional(readOnly = true)
    public List<DirectoryProfileResponse> lookup(@Valid @RequestBody DirectoryLookupRequest request) {
        if (request.userIds().isEmpty()) {
            return List.of();
        }
        return patients.findDirectoryEntries(request.userIds()).stream().map(DirectoryProfileResponse::from).toList();
    }

    @GetMapping("/patients/{patientId}")
    @Transactional(readOnly = true)
    public DirectoryProfileResponse patient(@PathVariable String patientId) {
        return patients.findDirectoryEntry(patientId.strip().toUpperCase(Locale.ROOT))
                .map(DirectoryProfileResponse::from)
                .orElseThrow(() -> ApiException.notFound("Patient not found"));
    }
}
