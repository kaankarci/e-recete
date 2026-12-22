package service.impl;

import entity.Patient;
import entity.Prescription;
import model.request.CreatePrescriptionRequest;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class PrescriptionContentMatcher {
    private PrescriptionContentMatcher() {
    }

    static boolean matches(Prescription saved, CreatePrescriptionRequest request) {
        return Objects.equals(saved.getPatientReference(), request.getPatientReference()) //hasta referans no
                && matchesPatient(saved.getPatient(), request.getPatientIdentityNumber()) //hasta
                && matchesPrescribedAt(saved.getPrescribedAt(), request.getPrescribedAt()) //reçete yazılan tarih-saat
                && matchesMedications(saved, request); //reçetedeki ilaçlar
    }

    private static boolean matchesMedications(Prescription saved, CreatePrescriptionRequest request) {
        Map<MedicationKey, Long> savedCounts = count(saved.getMedications().stream()
                .map(item -> new MedicationKey(item.getMedicationCode(), item.getQuantity())));
        Map<MedicationKey, Long> requestedCounts = count(request.getMedications().stream()
                .map(item -> new MedicationKey(item.getMedicationCode(), item.getQuantity())));
        return savedCounts.equals(requestedCounts);
    }

    private static Map<MedicationKey, Long> count(Stream<MedicationKey> keys) {
        return keys.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    private static boolean matchesPatient(Patient patient, Long identityNumber) {
        return patient == null ? identityNumber == null : patient.hasIdentityNumber(identityNumber);
    }

    private static boolean matchesPrescribedAt(OffsetDateTime saved, OffsetDateTime requested) {
        Instant savedInstant = saved == null ? null : saved.toInstant();
        return Objects.equals(savedInstant, storedInstant(requested));
    }

    // H2 TIMESTAMP(6) rounds fractional seconds to microseconds.
    private static Instant storedInstant(OffsetDateTime value) {
        return value == null ? null : value.toInstant().plusNanos(500).truncatedTo(ChronoUnit.MICROS);
    }

    private record MedicationKey(String code, int quantity) {
    }
}
