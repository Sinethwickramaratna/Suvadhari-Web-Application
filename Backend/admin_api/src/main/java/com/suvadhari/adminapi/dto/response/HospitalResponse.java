package com.suvadhari.adminapi.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/** A hospital with its location (latitude / longitude in decimal degrees, WGS 84). */
public record HospitalResponse(
        UUID id,
        String name,
        String address,
        Short provinceId,
        String province,
        Short districtId,
        String district,
        String phoneNumber,
        String email,
        BigDecimal latitude,
        BigDecimal longitude) {
}
