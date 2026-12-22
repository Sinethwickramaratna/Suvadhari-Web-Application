package com.suvadhari.adminapi.controller;

import java.util.List;

import com.suvadhari.adminapi.dto.request.CreateHospitalRequest;
import com.suvadhari.adminapi.dto.response.HospitalResponse;
import com.suvadhari.adminapi.service.HospitalService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET  /api/hospital/list  public: every hospital with its district, province and coordinates.
 * POST /api/hospital       ADMIN: add a hospital.
 */
@RestController
@RequestMapping("/api/hospital")
public class HospitalController {

    private final HospitalService hospitals;

    public HospitalController(HospitalService hospitals) {
        this.hospitals = hospitals;
    }

    @GetMapping("/list")
    public List<HospitalResponse> list() {
        return hospitals.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HospitalResponse create(@Valid @RequestBody CreateHospitalRequest request) {
        return hospitals.create(request);
    }
}
