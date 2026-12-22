package com.suvadhari.adminapi.controller;

import java.time.Duration;

import com.suvadhari.adminapi.dto.response.ReferenceDataResponse;
import com.suvadhari.adminapi.service.ReferenceDataService;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/reference-data  public: provinces with their districts, specialities, departments,
 * hospital roles, allergy and medical condition types, blood types.
 */
@RestController
public class ReferenceDataController {

    private final ReferenceDataService referenceData;

    public ReferenceDataController(ReferenceDataService referenceData) {
        this.referenceData = referenceData;
    }

    @GetMapping("/api/reference-data")
    public ResponseEntity<ReferenceDataResponse> all() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePublic())
                .body(referenceData.all());
    }
}
