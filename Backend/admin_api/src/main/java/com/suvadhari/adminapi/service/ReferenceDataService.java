package com.suvadhari.adminapi.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.dto.response.ReferenceDataResponse;
import com.suvadhari.adminapi.dto.response.ReferenceDataResponse.DistrictOption;
import com.suvadhari.adminapi.dto.response.ReferenceDataResponse.Option;
import com.suvadhari.adminapi.dto.response.ReferenceDataResponse.ProvinceOption;
import com.suvadhari.adminapi.entity.postgresql.AllergyType;
import com.suvadhari.adminapi.entity.postgresql.District;
import com.suvadhari.adminapi.entity.postgresql.Hospital;
import com.suvadhari.adminapi.entity.postgresql.MedicalConditionType;
import com.suvadhari.adminapi.entity.postgresql.Province;
import com.suvadhari.adminapi.model.BloodTypes;
import com.suvadhari.adminapi.model.ProfileDetails;
import com.suvadhari.adminapi.repository.AllergyTypeRepository;
import com.suvadhari.adminapi.repository.DepartmentRepository;
import com.suvadhari.adminapi.repository.DistrictRepository;
import com.suvadhari.adminapi.repository.HospitalRepository;
import com.suvadhari.adminapi.repository.HospitalRoleRepository;
import com.suvadhari.adminapi.repository.MedicalConditionTypeRepository;
import com.suvadhari.adminapi.repository.ProvinceRepository;
import com.suvadhari.adminapi.repository.SpecialityRepository;
import com.suvadhari.adminapi.service.PatientObservationService.NewEntry;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read access to the reference tables, and the checks that form values point at real rows. */
@Service
@Transactional(readOnly = true)
public class ReferenceDataService {

    private final ProvinceRepository provinces;
    private final DistrictRepository districts;
    private final SpecialityRepository specialities;
    private final DepartmentRepository departments;
    private final HospitalRoleRepository hospitalRoles;
    private final AllergyTypeRepository allergyTypes;
    private final MedicalConditionTypeRepository conditionTypes;
    private final HospitalRepository hospitals;

    public ReferenceDataService(ProvinceRepository provinces, DistrictRepository districts,
                                SpecialityRepository specialities, DepartmentRepository departments,
                                HospitalRoleRepository hospitalRoles, AllergyTypeRepository allergyTypes,
                                MedicalConditionTypeRepository conditionTypes, HospitalRepository hospitals) {
        this.provinces = provinces;
        this.districts = districts;
        this.specialities = specialities;
        this.departments = departments;
        this.hospitalRoles = hospitalRoles;
        this.allergyTypes = allergyTypes;
        this.conditionTypes = conditionTypes;
        this.hospitals = hospitals;
    }

    public ReferenceDataResponse all() {
        Map<Short, List<DistrictOption>> byProvince = districts.findAll(Sort.by("name")).stream()
                .collect(Collectors.groupingBy(District::getProvinceId,
                        Collectors.mapping(d -> new DistrictOption(d.getId(), d.getName()), Collectors.toList())));
        List<ProvinceOption> provinceOptions = provinces.findAll(Sort.by("id")).stream()
                .map(p -> new ProvinceOption(p.getId(), p.getName(), byProvince.getOrDefault(p.getId(), List.of())))
                .toList();
        return new ReferenceDataResponse(
                provinceOptions,
                options(specialities.findAll(Sort.by("name")), s -> new Option(s.getId(), s.getName())),
                options(departments.findAll(Sort.by("name")), d -> new Option(d.getId(), d.getName())),
                options(hospitalRoles.findAll(Sort.by("name")), r -> new Option(r.getId(), r.getName())),
                options(allergyTypes.findAll(Sort.by("name")), a -> new Option(a.getId(), a.getName())),
                options(conditionTypes.findAll(Sort.by("name")), c -> new Option(c.getId(), c.getName())),
                BloodTypes.ALL);
    }

    public Map<Short, String> provinceNames() {
        return provinces.findAll().stream().collect(Collectors.toMap(Province::getId, Province::getName));
    }

    public Map<Short, String> districtNames() {
        return districts.findAll().stream().collect(Collectors.toMap(District::getId, District::getName));
    }

    public void requireDistrictInProvince(Short provinceId, Short districtId) {
        if (!provinces.existsById(provinceId)) {
            throw ApiException.badRequest("Please choose a valid province");
        }
        District district = districts.findById(districtId)
                .orElseThrow(() -> ApiException.badRequest("Please choose a valid district"));
        if (!district.getProvinceId().equals(provinceId)) {
            throw ApiException.badRequest("The selected district is not in the selected province");
        }
    }

    public void requireSpeciality(UUID specialityId) {
        if (specialityId == null || !specialities.existsById(specialityId)) {
            throw ApiException.badRequest("Please choose a valid speciality");
        }
    }

    public void requireHospitalRole(UUID hospitalRoleId) {
        if (hospitalRoleId == null || !hospitalRoles.existsById(hospitalRoleId)) {
            throw ApiException.badRequest("Please choose a valid role in the hospital");
        }
    }

    public void requireDepartment(UUID departmentId) {
        if (departmentId != null && !departments.existsById(departmentId)) {
            throw ApiException.badRequest("Please choose a valid department");
        }
    }

    /** All the given hospitals, in the given order; 400 if any of them does not exist. */
    public List<Hospital> requireHospitals(Collection<UUID> hospitalIds) {
        Set<UUID> unique = new LinkedHashSet<>(hospitalIds);
        Map<UUID, Hospital> found = hospitals.findAllById(unique).stream()
                .collect(Collectors.toMap(Hospital::getId, Function.identity()));
        if (found.size() != unique.size()) {
            throw ApiException.badRequest("Please choose hospitals from the list");
        }
        return unique.stream().map(found::get).toList();
    }

    /** Checks each allergy / condition category and attaches its name. */
    public List<NewEntry> resolveEntries(List<ProfileDetails.MedicalEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> allergyNames = allergyTypes.findAll().stream()
                .collect(Collectors.toMap(AllergyType::getId, AllergyType::getName));
        Map<UUID, String> conditionNames = conditionTypes.findAll().stream()
                .collect(Collectors.toMap(MedicalConditionType::getId, MedicalConditionType::getName));
        List<NewEntry> resolved = new ArrayList<>();
        for (ProfileDetails.MedicalEntry entry : entries) {
            resolved.add(resolveEntry(entry, allergyNames, conditionNames));
        }
        return resolved;
    }

    public NewEntry resolveEntry(ProfileDetails.MedicalEntry entry) {
        return resolveEntries(List.of(entry)).get(0);
    }

    private static NewEntry resolveEntry(ProfileDetails.MedicalEntry entry, Map<UUID, String> allergyNames,
                                         Map<UUID, String> conditionNames) {
        String typeName = switch (entry.kind()) {
            case ALLERGY -> allergyNames.get(entry.typeId());
            case MEDICAL_CONDITION -> conditionNames.get(entry.typeId());
        };
        if (typeName == null) {
            throw ApiException.badRequest(entry.kind() == com.suvadhari.adminapi.model.MedicalEntryKind.ALLERGY
                    ? "Please choose a valid allergy type"
                    : "Please choose a valid medical condition type");
        }
        return new NewEntry(entry.kind(), entry.typeId(), typeName, entry.name());
    }

    private static <T> List<Option> options(List<T> rows, Function<T, Option> mapper) {
        return rows.stream().map(mapper).sorted(Comparator.comparing(Option::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }
}
