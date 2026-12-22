package controller;

import model.request.PatientMedicationSearchRequest;
import model.response.PrescriptionMedicationsResponse;

import java.util.List;

import model.response.PrescriptionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import model.request.CreatePrescriptionRequest;
import model.request.UpdatePrescriptionRequest;
import model.response.CreatedPrescriptionResponse;
import model.response.PrescriptionCreationResponse;
import service.PrescriptionService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Reçeteler", description = "Reçete oluşturma, güncelleme, görüntüleme, iptal ve hasta ilaçlarını sorgulama")
public class PrescriptionController {
    private final PrescriptionService service;

    @PostMapping("/prescriptions")
    @Operation(summary = "Reçete oluştur",
            description = "11 basamaklı hasta kimliği zorunludur. Yeni reçetenin kayıt numarasını döndürür (201). " +
                    "Aynı hastane kodu ve harici reçete numarasıyla aynı içerik tekrar gönderilirse aynı kayıt numarası döner (200). " +
                    "İçerik farklıysa 409 döner.")
    public ResponseEntity<CreatedPrescriptionResponse> create(@Valid @RequestBody CreatePrescriptionRequest request) {
        PrescriptionCreationResponse result = service.createPrescription(request);
        HttpStatus status = result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(new CreatedPrescriptionResponse(result.getId()));
    }

    @PutMapping("/prescriptions/{id}")
    @Operation(summary = "Reçeteyi güncelle",
            description = "Doktor adı, düzenlenme zamanı ve ilaçlar bağımsız güncellenir. Eksik veya null alanlar korunur. " +
                    "İlaç listesi önceki listenin yerini alır, boş liste tüm ilaçları kaldırır. Hasta ve hasta referansı değişmez. " +
                    "Başarıda 200, kayıt yoksa 404, iptal veya sürüm çakışmasında 409 döner.")
    public ResponseEntity<PrescriptionResponse> update(@PathVariable Long id,
                                                       @Valid @RequestBody UpdatePrescriptionRequest request) {
        return ResponseEntity.ok(service.updatePrescription(id, request));
    }

    @GetMapping("/prescriptions/{id}")
    @Operation(summary = "Reçete detaylarını getir",
            description = "Aktif reçeteyi ilaçlarıyla getirir. Reçete bulunamazsa veya iptal edilmişse 404 döner.")
    public ResponseEntity<PrescriptionResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findPrescriptionById(id));
    }

    @PatchMapping("/prescriptions/{id}/cancel")
    @Operation(summary = "Reçeteyi iptal et",
            description = "İlk ve tekrarlanan iptallerde 204, kayıt yoksa 404, sürüm çakışmasında 409 döner.")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        return service.cancelPrescription(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/patients/medications/search")
    @Operation(summary = "Hastanın ilaçlarını sorgula",
            description = "Yalnız aktif reçetelerin ilaçlarını gruplar. Hasta yoksa 404 (10007), aktif reçete yoksa 404 (10009) döner.")
    public ResponseEntity<List<PrescriptionMedicationsResponse>> searchMedications(
            @Valid @RequestBody PatientMedicationSearchRequest request) {
        return ResponseEntity.ok(service.findMedicationsByPatientIdentityNumber(request.getPatientIdentityNumber()));
    }
}
