package com.suvadhari.backend.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.suvadhari.backend.common.error.ApiException;
import com.suvadhari.backend.dto.request.CreateHospitalRequest;
import com.suvadhari.backend.dto.response.HospitalResponse;
import com.suvadhari.backend.entity.postgresql.Hospital;
import com.suvadhari.backend.repository.HospitalRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Hospitals in PostgreSQL. */
@Service
public class HospitalService {

    private static final Logger log = LoggerFactory.getLogger(HospitalService.class);

    private final HospitalRepository hospitals;
    private final ReferenceDataService referenceData;

    public HospitalService(HospitalRepository hospitals, ReferenceDataService referenceData) {
        this.hospitals = hospitals;
        this.referenceData = referenceData;
    }

    @Transactional(readOnly = true)
    public List<HospitalResponse> list() {
        Map<Short, String> provinceNames = referenceData.provinceNames();
        Map<Short, String> districtNames = referenceData.districtNames();
        return hospitals.findAll(Sort.by("name")).stream()
                .map(h -> toResponse(h, provinceNames, districtNames))
                .toList();
    }

    @Transactional
    public HospitalResponse create(CreateHospitalRequest request) {
        referenceData.requireDistrictInProvince(request.provinceId(), request.districtId());
        String name = request.name().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (hospitals.existsByName(name)) {
            throw ApiException.conflict("A hospital with this name already exists");
        }
        if (hospitals.existsByEmail(email)) {
            throw ApiException.conflict("A hospital with this email already exists");
        }
        Hospital hospital = hospitals.save(new Hospital(name, request.address().trim(), request.provinceId(),
                request.districtId(), request.phoneNumber().trim(), email, request.latitude(), request.longitude()));
        log.info("Hospital created: {} ({})", hospital.getName(), hospital.getId());
        return toResponse(hospital, referenceData.provinceNames(), referenceData.districtNames());
    }

    private static HospitalResponse toResponse(Hospital h, Map<Short, String> provinceNames,
                                               Map<Short, String> districtNames) {
        return new HospitalResponse(h.getId(), h.getName(), h.getAddress(), h.getProvinceId(),
                provinceNames.get(h.getProvinceId()), h.getDistrictId(), districtNames.get(h.getDistrictId()),
                h.getPhoneNumber(), h.getEmail(), h.getLatitude(), h.getLongitude());
    }
}
