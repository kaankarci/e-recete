import com.fasterxml.jackson.databind.JsonNode;

import dao.PrescriptionRepository;
import entity.Prescription;
import model.response.CreatedPrescriptionResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest(classes = Application.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:prescription_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PrescriptionTest {
    @Autowired
    TestRestTemplate http;
    @Autowired
    JdbcTemplate db;
    @Autowired
    PrescriptionRepository prescriptions;

    private static final String VALID = """
            {
              "hospitalCode": "Örnek Hastane",
              "externalPrescriptionId": "REC-001",
              "patientReference": "HASTA-001",
              "patientIdentityNumber": 10000000091,
              "medications": [
                {"medicationCode": "ILAC-01", "quantity": 2},
                {"medicationCode": "ILAC-02", "quantity": 1}
              ]
            }
            """;

    private HttpEntity<String> json(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    @Test
    void replayKeepsOriginalTrimmedDoctorName() {
        String body = VALID.replace("\"patientReference\":", "\"doctorName\": \"  Dr. Deniz Yılmaz  \", \"patientReference\":");
        Long id = post(body).getBody().getId();
        ResponseEntity<CreatedPrescriptionResponse> replay = post(body.replace("Dr. Deniz Yılmaz", "Dr. Ece Kaya"));
        JsonNode saved = http.getForObject("/api/prescriptions/{id}", JsonNode.class, replay.getBody().getId());
        assertThat(List.of(saved))
                .extracting(item -> item.path("id").asLong(), item -> item.path("doctorName").asText())
                .containsExactly(tuple(id, "Dr. Deniz Yılmaz"));
    }

    @Test
    void logsSuccessfulCreation() {
        Long id = post(VALID.replace("REC-001", "REC-KAYIT-BASARILI")).getBody().getId();
        assertThat(db.queryForList("""
                select operation_result from prescription_operation_log
                where prescription_id = ? and operation_type = 'CREATE'
                """, String.class, id)).containsExactly("SUCCESS");
    }

    @Test
    void logsFailedUpdateOfCancelledPrescription() throws Exception {
        Long id = post(VALID.replace("REC-001", "REC-KAYIT-IPTAL")).getBody().getId();
        cancel(id);
        put(id, "{\"medications\":[]}");
        assertThat(db.queryForList("""
                select operation_result from prescription_operation_log
                where prescription_id = ? and operation_type = 'UPDATE'
                """, String.class, id)).containsExactly("FAIL");
    }

    private ResponseEntity<JsonNode> put(Long id, String body) {
        return http.exchange("/api/prescriptions/{id}", HttpMethod.PUT, json(body), JsonNode.class, id);
    }

    @Test
    void updatesDoctorAndDateIndependentlyWithoutReplacingMedications() {
        Long id = post(identifiedRequest("REC-ALANLAR", 10000000015L)).getBody().getId();
        put(id, """
                {"doctorName":"Dr. Duru Çınar"}
                """);
        put(id, """
                {"prescribedAt":"2026-04-10T07:00:00Z"}
                """);
        JsonNode saved = http.getForObject("/api/prescriptions/{id}", JsonNode.class, id);
        assertThat(List.of(saved))
                .extracting(item -> item.path("doctorName").asText(),
                        item -> OffsetDateTime.parse(item.path("prescribedAt").asText()).toInstant(),
                        item -> item.findValuesAsText("medicationCode").stream().sorted().toList())
                .containsExactly(tuple("Dr. Duru Çınar",
                        Instant.parse("2026-04-10T07:00:00Z"), List.of("ILAC-01", "ILAC-02")));
    }

    @Test
    void replacesPrescriptionContentAndDeletesOldMedicationRows() {
        Long id = post(identifiedRequest("REC-GUNCELLEME", 10000000011L)).getBody().getId();
        put(id, """
                {"medications":[{"medicationCode":"ILAC-04","quantity":2}]}
                """);
        assertThat(db.queryForList("select medication_code from medication where prescription_id = ?",
                String.class, id)).containsExactly("ILAC-04");
    }

    @Test
    void rejectsUpdatesToMissingOrCancelledPrescriptions() throws Exception {
        String body = "{\"medications\":[]}";
        Long id = post(VALID.replace("REC-001", "REC-IPTAL-GUNCELLEME")).getBody().getId();
        cancel(id);
        assertThat(List.of(put(-1L, body).getStatusCode(), put(id, body).getStatusCode()))
                .containsExactly(HttpStatus.NOT_FOUND, HttpStatus.CONFLICT);
    }

    private HttpResponse<String> cancel(Long id) throws Exception {
        URI uri = URI.create(http.getRootUri() + "/api/prescriptions/" + id + "/cancel");
        HttpRequest request = HttpRequest.newBuilder(uri).method("PATCH", HttpRequest.BodyPublishers.noBody()).build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void repeatedCancellationReturnsNoContent() throws Exception {
        Long id = post(identifiedRequest("REC-IPTAL", 10000000009L)).getBody().getId();
        assertThat(List.of(cancel(id).statusCode(), cancel(id).statusCode())).containsExactly(204, 204);
    }

    @Test
    void cancellingMissingPrescriptionReturnsNotFound() throws Exception {
        HttpResponse<String> response = cancel(-1L);
        assertThat(response.statusCode()).isEqualTo(404);
    }

    private String withMedications(String jsonArray) {
        return VALID.substring(0, VALID.indexOf('[')) + jsonArray + "}";
    }

    @Test
    void acceptsEmptyMedicationList() {
        ResponseEntity<CreatedPrescriptionResponse> response = post(withMedications("[]").replace("REC-001", "REC-BOS"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void rejectsInvalidInput() {
        String zeroQuantity = VALID.replace("\"quantity\": 1", "\"quantity\": 0");
        for (String invalid : List.of("{", zeroQuantity, withMedications("null"), withMedications("[null]"),
                VALID.replace("\"patientIdentityNumber\": 10000000091,", ""),
                VALID.replace("10000000091", "null"),
                identifiedRequest("REC-ALT", 9_999_999_999L), identifiedRequest("REC-UST", 100_000_000_000L),
                identifiedRequest("REC-KESIR", 10000000001L).replace("10000000001", "10000000001.5"),
                VALID.replace("REC-001", " "), VALID.replace("REC-001", "X".repeat(256)),
                VALID.replace("\"externalPrescriptionId\": \"REC-001\",", ""),
                VALID.replace("Örnek Hastane", " "), VALID.replace("Örnek Hastane", "A".repeat(256)))) {
            ResponseEntity<String> response = http.postForEntity("/api/prescriptions", json(invalid), String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    @Test
    void medicationSearchReturnsNullForBlankDoctor() {
        String body = identifiedRequest("REC-GRUP", 10000000007L);
        String blank = body.replace("\"patientReference\":", "\"doctorName\": \"   \", \"patientReference\":");
        post(blank);
        ResponseEntity<JsonNode> search = http.postForEntity("/api/patients/medications/search",
                json("{\"patientIdentityNumber\":10000000007}"), JsonNode.class);
        assertThat(search.getBody().get(0).path("doctorName").isNull()).isTrue();
    }

    private ResponseEntity<CreatedPrescriptionResponse> post(String body) {
        return http.postForEntity("/api/prescriptions", json(body), CreatedPrescriptionResponse.class);
    }

    @Test
    void rejectsMissingOrInvalidIdentityInMedicationSearch() {
        for (String value : List.of("null", "9999999999", "100000000000", "10000000001.5")) {
            ResponseEntity<String> response = http.postForEntity("/api/patients/medications/search",
                    json("{\"patientIdentityNumber\":" + value + "}"), String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    @Test
    void cancelledPrescriptionIsHiddenFromDetail() throws Exception {
        Long id = post(VALID.replace("REC-001", "REC-IPTAL-DETAY")).getBody().getId();
        cancel(id);
        ResponseEntity<JsonNode> detail = http.getForEntity("/api/prescriptions/{id}", JsonNode.class, id);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void searchExcludesCancelledPrescriptions() throws Exception {
        Long id = post(identifiedRequest("REC-IPTAL-ARAMA", 10000000081L)).getBody().getId();
        cancel(id);
        ResponseEntity<JsonNode> response = http.postForEntity("/api/patients/medications/search",
                json("{\"patientIdentityNumber\":10000000081}"), JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().path("errorCode").asLong()).isEqualTo(10009L);
        assertThat(response.getBody().path("errorMessage").asText()).isEqualTo("Hastaya ait aktif reçete bulunamadı");
    }

    @Test
    void missingPatientReturnsStandardError() {
        ResponseEntity<JsonNode> response = http.postForEntity("/api/patients/medications/search",
                json("{\"patientIdentityNumber\":10000000083}"), JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().path("errorCode").asLong()).isEqualTo(10007L);
    }

    @Test
    void rejectsBlankOrOversizedMedicationCode() {
        for (String code : List.of("  ", "A".repeat(256))) {
            assertThat(post(VALID.replace("ILAC-01", code)).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    @Test
    void medicationOnlyUpdateInvalidatesStalePrescription() {
        Long id = post(VALID.replace("REC-001", "REC-SURUM")).getBody().getId();
        Prescription stale = prescriptions.findById(id).orElseThrow();
        put(id, "{\"medications\":[]}");
        stale.setDoctorName("Dr. Örnek");
        assertThatThrownBy(() -> prescriptions.saveAndFlush(stale))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    private String identifiedRequest(String externalId, Long identity) {
        return VALID.replace("REC-001", externalId)
                .replace("10000000091", identity.toString())
                .replace("\"medications\":", "\"prescribedAt\": \"2026-01-15T14:30:00+03:00\", \"medications\":");
    }

    @Test
    void replaysReorderedItemsAndEquivalentInstant() {
        String firstBody = identifiedRequest("REC-TEKRAR", 10000000001L);
        String m1 = "{\"medicationCode\": \"ILAC-01\", \"quantity\": 2}";
        String m2 = "{\"medicationCode\": \"ILAC-02\", \"quantity\": 1}";
        String prefix = firstBody.substring(0, firstBody.indexOf('['));
        ResponseEntity<CreatedPrescriptionResponse> first = post(prefix + "[" + m1 + "," + m1 + "," + m2 + "]}");
        Long id = first.getBody().getId();
        String replay = prefix.replace("14:30:00+03:00", "11:30:00Z") + "[" + m2 + "," + m1 + "," + m1 + "]}";
        ResponseEntity<CreatedPrescriptionResponse> second = post(replay);
        assertThat(second.getBody().getId()).isEqualTo(id);
    }

    @Test
    void rejectsConflictingContent() {
        String body = identifiedRequest("REC-CAKISMA", 10000000002L);
        post(body);
        for (String changed : List.of(body.replace("HASTA-001", "HASTA-002"),
                body.replace("10000000002", "10000000003"), body.replace("14:30", "14:31"),
                body.replace("\"quantity\": 2", "\"quantity\": 3"),
                body.replace("\"medications\": [", "\"medications\": [{\"medicationCode\":\"ILAC-01\",\"quantity\":2},"))) {
            ResponseEntity<String> result = http.postForEntity("/api/prescriptions", json(changed), String.class);
            assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        }
    }

    @Test
    void concurrentFirstSubmissionsPersistOnlyOnePrescription() throws Exception {
        String body = identifiedRequest("REC-ESZAMANLI", 10000000004L);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<ResponseEntity<CreatedPrescriptionResponse>> submit = () -> {
            start.await(10, TimeUnit.SECONDS);
            return post(body);
        };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<ResponseEntity<CreatedPrescriptionResponse>> left = pool.submit(submit);
            Future<ResponseEntity<CreatedPrescriptionResponse>> right = pool.submit(submit);
            ResponseEntity<CreatedPrescriptionResponse> first = left.get(20, TimeUnit.SECONDS);
            ResponseEntity<CreatedPrescriptionResponse> second = right.get(20, TimeUnit.SECONDS);
            List<Integer> statuses = List.of(first.getStatusCode().value(), second.getStatusCode().value());
            assertThat(statuses.stream().sorted().toList()).isIn(List.of(200, 201), List.of(201, 500));
            if (statuses.contains(200)) {
                assertThat(first.getBody().getId()).isNotNull().isEqualTo(second.getBody().getId());
            }
            assertThat(db.queryForObject("select count(*) from prescription where hospital_code = ? and external_prescription_id = ?",
                    Integer.class, "Örnek Hastane", "REC-ESZAMANLI")).isOne();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void databaseRejectsDuplicateBusinessKeyEvenWithoutService() {
        String body = VALID.replace("REC-001", "REC-VT");
        post(body);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> db.update(
                        "insert into prescription (id, hospital_code, external_prescription_id, patient_id) " +
                                "select ?, hospital_code, external_prescription_id, patient_id from prescription " +
                                "where hospital_code = ? and external_prescription_id = ?",
                        -100L, "Örnek Hastane", "REC-VT"))
                .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
    }
}
