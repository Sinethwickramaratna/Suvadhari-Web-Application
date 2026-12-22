package com.suvadhari.adminapi.hospital;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.suvadhari.adminapi.entity.postgresql.District;
import com.suvadhari.adminapi.entity.postgresql.Hospital;
import com.suvadhari.adminapi.entity.postgresql.Province;
import com.suvadhari.adminapi.repository.DistrictRepository;
import com.suvadhari.adminapi.repository.HospitalRepository;
import com.suvadhari.adminapi.repository.ProvinceRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Inserts the hospitals from seed/hospitals.json that are not in PostgreSQL yet (matched by
 * name), with their coordinates. Province and district names are matched to the reference
 * tables ("Western" or "Western Province" both work). Runs at startup when SEED_HOSPITALS=true.
 */
@Component
@ConditionalOnProperty(name = "app.seed.hospitals", havingValue = "true")
public class HospitalSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(HospitalSeeder.class);

    private final HospitalRepository hospitals;
    private final ProvinceRepository provinces;
    private final DistrictRepository districts;
    private final JsonMapper json;

    public HospitalSeeder(HospitalRepository hospitals, ProvinceRepository provinces, DistrictRepository districts,
                          JsonMapper json) {
        this.hospitals = hospitals;
        this.provinces = provinces;
        this.districts = districts;
        this.json = json;
    }

    record SeedHospital(String name, String address, String province, String district, String phoneNumber,
                        String email, BigDecimal latitude, BigDecimal longitude) {
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        List<SeedHospital> seed;
        try (InputStream in = new ClassPathResource("seed/hospitals.json").getInputStream()) {
            seed = json.readValue(in, new TypeReference<List<SeedHospital>>() {
            });
        }
        Map<String, Province> provinceByName = provinces.findAll().stream()
                .collect(Collectors.toMap(p -> key(p.getName()), p -> p));
        Map<String, District> districtByName = districts.findAll().stream()
                .collect(Collectors.toMap(d -> key(d.getName()), d -> d));

        int inserted = 0;
        int skipped = 0;
        for (SeedHospital h : seed) {
            if (hospitals.existsByName(h.name())) {
                continue;
            }
            Province province = provinceByName.get(key(h.province()));
            District district = districtByName.get(key(h.district()));
            if (province == null || district == null || !district.getProvinceId().equals(province.getId())
                    || h.latitude() == null || h.longitude() == null) {
                log.warn("Hospital seed: skipped '{}' (unknown province/district or missing coordinates)", h.name());
                skipped++;
                continue;
            }
            hospitals.save(new Hospital(h.name(), h.address(), province.getId(), district.getId(), h.phoneNumber(),
                    h.email().toLowerCase(Locale.ROOT), h.latitude(), h.longitude()));
            inserted++;
        }
        log.info("Hospital seed: {} inserted, {} skipped, {} already present", inserted, skipped,
                seed.size() - inserted - skipped);
    }

    /** "Western Province" and "Western" give the same key. */
    private static String key(String name) {
        String k = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        return k.endsWith(" province") ? k.substring(0, k.length() - " province".length()) : k;
    }
}
