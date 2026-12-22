package com.suvadhari.adminapi.service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.repository.PatientProfileRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds the 13-character patient ID, e.g. {@code AP1995519001P}:
 *
 * <pre>
 *  AP    first letter of the first name + first letter of the last name
 *  1995  birth year
 *  519   days from the date of birth to the registration date, mod 1000 (zero-padded)
 *  001   how many patient IDs already start with the 9 characters before it, + 1
 *  P     patient
 * </pre>
 *
 * Gender plays no part. A letter that is not A-Z after removing accents (for example a
 * name written in Sinhala or Tamil script) becomes 'X', so the ID is always plain ASCII.
 *
 * <p>Concurrency: two registrations with the same 9-character prefix would count the same
 * number. {@link #generate} therefore takes a PostgreSQL transaction-level advisory lock on
 * the prefix, so they run one after the other; the lock is released when the registration
 * transaction commits, after the new ID is visible to the next count.
 */
@Component
public class PatientIdGenerator {

    static final int MAX_SEQUENCE = 999;

    private final PatientProfileRepository patients;

    @PersistenceContext
    private EntityManager entityManager;

    public PatientIdGenerator(PatientProfileRepository patients) {
        this.patients = patients;
    }

    /** Must run inside the transaction that saves the patient, so the lock covers the insert. */
    @Transactional(propagation = Propagation.MANDATORY)
    public String generate(String firstName, String lastName, LocalDate dateOfBirth, LocalDate registeredOn) {
        String prefix = prefix(firstName, lastName, dateOfBirth, registeredOn);
        entityManager.createNativeQuery("select 1 from (select pg_advisory_xact_lock(hashtext(:key))) l")
                .setParameter("key", "patient_id:" + prefix)
                .getSingleResult();

        // Normally count + 1 is free. If an ID in the middle was ever deleted, the count is lower
        // than the highest number in use, so step forward to the next free one.
        for (long sequence = patients.countByPrefix(prefix) + 1; sequence <= MAX_SEQUENCE; sequence++) {
            String candidate = format(prefix, sequence);
            if (!patients.existsById(candidate)) {
                return candidate;
            }
        }
        throw new ApiException(HttpStatus.CONFLICT,
                "We couldn't create a patient ID for these details. Please contact support.");
    }

    /** The first 9 characters: initials, birth year, and days since birth mod 1000. */
    static String prefix(String firstName, String lastName, LocalDate dateOfBirth, LocalDate registeredOn) {
        long days = ChronoUnit.DAYS.between(dateOfBirth, registeredOn);
        if (days < 0) {
            throw ApiException.badRequest("Date of birth cannot be in the future");
        }
        if (dateOfBirth.getYear() < 1000 || dateOfBirth.getYear() > 9999) {
            throw ApiException.badRequest("Please enter a valid date of birth");
        }
        return "" + initial(firstName) + initial(lastName)
                + String.format(Locale.ROOT, "%04d", dateOfBirth.getYear())
                + String.format(Locale.ROOT, "%03d", days % 1000);
    }

    static String format(String prefix, long sequence) {
        return prefix + String.format(Locale.ROOT, "%03d", sequence) + "P";
    }

    static char initial(String name) {
        if (name == null || name.isBlank()) {
            return 'X';
        }
        String plain = Normalizer.normalize(name.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        char first = plain.isEmpty() ? 'X' : Character.toUpperCase(plain.charAt(0));
        return first >= 'A' && first <= 'Z' ? first : 'X';
    }
}
