package service;

import model.response.PrescriptionCreationResponse;
import model.response.PrescriptionMedicationsResponse;

import java.util.List;

import model.response.PrescriptionResponse;

import model.request.CreatePrescriptionRequest;
import model.request.UpdatePrescriptionRequest;


public interface PrescriptionService {

    /**
     * Yeni bir reçete oluşturur. Aynı hastane kodu ve dış reçete numarasıyla
     * aynı içerik tekrar gönderilirse yeni kayıt açmadan mevcut reçetenin ID’sini döndürür.
     *
     * Aynı anahtarla farklı içerik gönderilirse istek reddedilir.
     */
    PrescriptionCreationResponse createPrescription(CreatePrescriptionRequest request);

    /**
     * Merkezi kayıt ID’sine göre aktif reçeteyi ilaçlarıyla birlikte getirir.
     */
    PrescriptionResponse findPrescriptionById(Long id);

    /**
     * Aktif reçetenin düzenlenebilir içeriğini ve ilaçlarını değiştirir.
     * Kayıt yoksa OperationResultException fırlatır, iptal edilmiş reçetede güncellemeyi reddeder.
     */
    PrescriptionResponse updatePrescription(Long id, UpdatePrescriptionRequest request);

    /**
     * Reçeteyi silmeden iptal eder. Daha önce iptal edilmişse de true, kayıt yoksa OperationResultException fırlatır.
     */
    boolean cancelPrescription(Long id);

    /**
     * Hastanın aktif reçetelerindeki ilaçları reçete bazında gruplar. Hasta veya aktif reçete yoksa OperationResultException fırlatır.
     */
    List<PrescriptionMedicationsResponse> findMedicationsByPatientIdentityNumber(Long identityNumber);
}
