package com.suvadhari.adminapi.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.dto.request.AddMeasurementRequest;
import com.suvadhari.adminapi.dto.request.MedicalEntryRequest;
import com.suvadhari.adminapi.dto.response.FamilyMemberView;
import com.suvadhari.adminapi.dto.response.MedicalEntryView;
import com.suvadhari.adminapi.dto.response.ObservationsResponse;
import com.suvadhari.adminapi.dto.response.PatientSearchResult;
import com.suvadhari.adminapi.dto.response.PatientSummary;
import com.suvadhari.adminapi.entity.mongodb.FamilyNetwork;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation.Measurement;
import com.suvadhari.adminapi.entity.postgresql.User;
import com.suvadhari.adminapi.model.BloodTypes;
import com.suvadhari.adminapi.model.PatientMatch;
import com.suvadhari.adminapi.model.ProfileDetails;
import com.suvadhari.adminapi.repository.PatientProfileRepository;
import com.suvadhari.adminapi.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The patient portal: dashboard, health observations and family network.
 * Who the patients are comes from PostgreSQL; observations and family links from MongoDB.
 */
@Service
public class PatientService {

    private static final Logger log = LoggerFactory.getLogger(PatientService.class);
    private static final Set<String> RELATIONSHIPS =
            Set.of("Father", "Mother", "Sibling", "Spouse", "Child", "Grandparent", "Other");
    private static final int SEARCH_LIMIT = 20;
    private static final int MAX_FAMILY_MEMBERS = 50;

    private final UserRepository users;
    private final PatientProfileRepository patients;
    private final PatientObservationService observations;
    private final FamilyNetworkService familyNetworks;
    private final ReferenceDataService referenceData;
    private final AuditorAware<UUID> auditor;
    private final Clock clock;

    public PatientService(UserRepository users, PatientProfileRepository patients,
                          PatientObservationService observations, FamilyNetworkService familyNetworks,
                          ReferenceDataService referenceData, AuditorAware<UUID> auditor, Clock clock) {
        this.users = users;
        this.patients = patients;
        this.observations = observations;
        this.familyNetworks = familyNetworks;
        this.referenceData = referenceData;
        this.auditor = auditor;
        this.clock = clock;
    }

    // --- dashboard and observations ------------------------------------------------------

    @Transactional(readOnly = true)
    public PatientSummary dashboard(String patientId, UUID userId) {
        User user = users.findById(userId).orElseThrow(() -> ApiException.notFound("Patient profile not found"));
        Optional<PatientObservation> doc = observations.find(patientId);
        return new PatientSummary(
                patientId,
                user.getFirstName() + " " + user.getLastName(),
                Period.between(user.getDateOfBirth(), LocalDate.now(clock.withZone(RegistrationService.SRI_LANKA))).getYears(),
                doc.flatMap(PatientObservation::latestWeight).map(Measurement::value).orElse(null),
                doc.flatMap(PatientObservation::latestHeight).map(Measurement::value).orElse(null),
                doc.map(PatientObservation::getBloodType).orElse(null),
                doc.map(d -> d.getMedicalEntries().stream().map(MedicalEntryView::from).toList()).orElse(List.of()));
    }

    public ObservationsResponse observations(String patientId) {
        return observations.find(patientId).map(ObservationsResponse::from)
                .orElseGet(() -> ObservationsResponse.empty(patientId));
    }

    public ObservationsResponse addMeasurements(String patientId, UUID userId, AddMeasurementRequest request) {
        return ObservationsResponse.from(observations.addMeasurements(patientId, userId, request.weight(),
                request.height(), request.measuredAt()));
    }

    public ObservationsResponse setBloodType(String patientId, UUID userId, String bloodType) {
        return ObservationsResponse.from(observations.setBloodType(patientId, userId, BloodTypes.normalize(bloodType)));
    }

    public ObservationsResponse addEntry(String patientId, UUID userId, MedicalEntryRequest request) {
        PatientObservationService.NewEntry entry = referenceData.resolveEntry(
                new ProfileDetails.MedicalEntry(request.kind(), request.typeId(), request.name().trim()));
        return ObservationsResponse.from(observations.addEntry(patientId, userId, entry));
    }

    public ObservationsResponse removeEntry(String patientId, String entryId) {
        return ObservationsResponse.from(observations.removeEntry(patientId, entryId));
    }

    // --- family network --------------------------------------------------------------------

    /** Case-insensitive search by name, or exact match on patient ID. Input is matched literally. */
    @Transactional(readOnly = true)
    public List<PatientSearchResult> search(String text, String excludePatientId) {
        String term = text.trim();
        String pattern = "%" + escapeLike(term.toLowerCase(Locale.ROOT)) + "%";
        return patients.search(pattern, term.toUpperCase(Locale.ROOT), excludePatientId, PageRequest.of(0, SEARCH_LIMIT))
                .stream().map(PatientSearchResult::from).toList();
    }

    @Transactional(readOnly = true)
    public void addFamilyMember(String patientId, String memberPatientId, String relationship) {
        String memberId = memberPatientId.trim().toUpperCase(Locale.ROOT);
        if (patientId.equals(memberId)) {
            throw ApiException.badRequest("You cannot add yourself as a family member");
        }
        if (!RELATIONSHIPS.contains(relationship)) {
            throw ApiException.badRequest("Please choose a valid relationship");
        }
        if (!patients.existsById(memberId)) {
            throw ApiException.notFound("No patient found with that patient ID");
        }
        FamilyNetwork network = familyNetworks.find(patientId).orElseGet(() -> new FamilyNetwork(patientId));
        if (network.contains(memberId)) {
            throw ApiException.badRequest("Family member already added");
        }
        if (network.getMembers().size() >= MAX_FAMILY_MEMBERS) {
            throw ApiException.badRequest("You have reached the maximum number of family members");
        }
        network.add(new FamilyNetwork.Member(memberId, relationship, clock.instant(),
                auditor.getCurrentAuditor().orElse(null)));
        familyNetworks.save(network);
        log.info("Family member {} added for {}", memberId, patientId);
    }

    @Transactional(readOnly = true)
    public List<FamilyMemberView> listFamilyMembers(String patientId) {
        List<FamilyNetwork.Member> members = familyNetworks.find(patientId)
                .map(FamilyNetwork::getMembers).orElse(List.of());
        if (members.isEmpty()) {
            return List.of();
        }
        Map<String, PatientMatch> byId = patients.findMatches(members.stream().map(FamilyNetwork.Member::patientId).toList())
                .stream().collect(Collectors.toMap(PatientMatch::patientId, Function.identity()));
        return members.stream()
                .map(m -> {
                    PatientMatch match = byId.get(m.patientId());
                    return new FamilyMemberView(m.patientId(), m.relationship(), m.addedAt(),
                            match == null ? null : PatientSearchResult.from(match));
                })
                .toList();
    }

    public void removeFamilyMember(String patientId, String memberPatientId) {
        String memberId = memberPatientId.trim().toUpperCase(Locale.ROOT);
        FamilyNetwork network = familyNetworks.find(patientId)
                .orElseThrow(() -> ApiException.notFound("No family members found"));
        if (network.remove(memberId)) {
            familyNetworks.save(network);
            log.info("Family member {} removed for {}", memberId, patientId);
        }
    }

    /** Makes '%', '_' and '\' in the user's text literal inside a LIKE pattern (escape char '\'). */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
