package model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorMessages {
    CREATE_ERROR(10000L, "kayıt olusturulamadı"),
    PRESCRIPTION_NOT_FOUND(10001L, "Reçete bulunamadı"),
    PRESCRIPTION_CANCELLED(10002L, "İptal edilmiş reçete güncellenemez"),
    VALIDATION_ERROR(10003L, "İstek alanları doğrulanamadı"),
    INVALID_REQUEST(10004L, "İstek biçimi geçersiz"),
    HTTP_ERROR(10005L, "İstek işlenemedi"),
    INTERNAL_ERROR(10006L, "Beklenmeyen bir sunucu hatası oluştu"),
    PATIENT_NOT_FOUND(10007L, "Hasta bulunamadı"),
    CONCURRENT_UPDATE(10008L, "Reçete başka bir işlemde değişti. Güncel kaydı tekrar okuyun."),
    NO_ACTIVE_PRESCRIPTION(10009L, "Hastaya ait aktif reçete bulunamadı");

    private final Long errorCode;
    private final String errorMessage;
}
