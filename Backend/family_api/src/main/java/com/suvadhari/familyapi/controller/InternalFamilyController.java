package com.suvadhari.familyapi.controller;

import java.util.UUID;

import com.suvadhari.familyapi.dto.response.BiologicalRelativesResponse;
import com.suvadhari.familyapi.service.HereditaryRelativesService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Service-to-service API (X-Internal-Api-Key; never exposed through the gateway).
 *
 * <pre>
 * GET /internal/family/users/{userId}/biological-relatives?maxDegree=3
 * </pre>
 * For clinical services supporting hereditary-risk workflows. Returns user ids and kinship only;
 * the caller is responsible for authorization and consent before it reads any clinical record.
 */
@RestController
@RequestMapping("/internal/family")
public class InternalFamilyController {

    private final HereditaryRelativesService hereditary;

    public InternalFamilyController(HereditaryRelativesService hereditary) {
        this.hereditary = hereditary;
    }

    @GetMapping("/users/{userId}/biological-relatives")
    public BiologicalRelativesResponse biologicalRelatives(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "3") @Min(value = 1, message = "maxDegree must be at least 1")
            @Max(value = 6, message = "maxDegree can be at most 6") int maxDegree) {
        return hereditary.biologicalRelatives(userId, maxDegree);
    }
}
