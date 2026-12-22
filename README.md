# Merkezi e-Reçete

Bu PoC, hastanelerin gönderdiği reçeteleri tek merkezde kaydeder ve her reçeteye bir ID verir. Hastane sistemini Swagger UI üzerinden simüle edebilirsiniz. Gerçek bir sağlık sistemine bağlantı yoktur. Yalnızca kurgu veri kullanın.

## Kurulum

JDK 17 kurulu olmalı ve `JAVA_HOME` JDK klasörünü göstermeli. Maven Wrapper ilk çalıştırmada Maven ve bağımlılıkları indirir.

Temiz bir proje kopyasında H2 boş başlar. Veriler sonraki çalıştırmalar için `data` klasöründe saklanır.

Proje klasöründe PowerShell açıp çalıştırın.

```powershell
.\mvnw.cmd package
java -jar .\target\e-recete-0.0.1.jar
```

Paketleme testleri de çalıştırır. Yalnızca testleri çalıştırmak için `.\mvnw.cmd test` kullanın. Testler ayrı bir bellek içi H2 veritabanı kullanır.

## İlk reçete

[Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) içinde **POST /api/prescriptions** işlemini açın. **Try it out** ile aşağıdaki örneği yapıştırıp **Execute** düğmesine basın.

```json
{
  "hospitalCode": "ORNEK-HASTANE",
  "externalPrescriptionId": "REC-DEMO-001",
  "patientReference": "HASTA-001",
  "patientIdentityNumber": 10000000091,
  "doctorName": "Dr. Deniz Yılmaz",
  "prescribedAt": "2026-04-10T10:00:00+03:00",
  "medications": [
    {"medicationCode": "ILAC-01", "quantity": 2},
    {"medicationCode": "ILAC-02", "quantity": 1}
  ]
}
```

İlk istekte **201** döner. Yanıttaki `id` değerini **GET /api/prescriptions/{id}** alanına girerek reçeteyi ve ilaçlarını görebilirsiniz. Aynı POST’u tekrar gönderdiğinizde **200** ve aynı ID döner.

Uygulama açıkken ikinci bir PowerShell penceresinde proje kökünden `.\scripts\seed-demo.ps1` çalıştırarak üç hayalî hastaya ait sekiz örnek reçeteyi yükleyebilirsiniz. Betik yalnızca yerel API’ye istek gönderir.

## İş kuralları

- Hastane kodu ve harici reçete numarası birlikte benzersizdir. Hasta, hasta referansı, düzenlenme anı veya ilaçlar farklıysa aynı anahtarla gönderilen POST **409** döner. Yalnız doktor adının değişmesi yeni kayıt oluşturmaz ve mevcut adı değiştirmez. Eşzamanlı ilk isteklerde veritabanı ikinci kaydı engeller. Otomatik tekrar olmadığı için bir istek **500** alabilir.
- Hasta kimliği 11 basamaklı ve zorunludur. Detay ve hasta ilaç sorguları yalnız `ACTIVE` reçeteleri getirir. Hasta yoksa **404 / 10007**, aktif reçetesi yoksa **404 / 10009** döner.
- PUT yalnız gönderilen, `null` olmayan doktor adı, tarih ve ilaç listesini günceller. Liste eskisinin yerini alır. PATCH ile iptal kaydı silmez, durumu `CANCELLED` yapar. Tekrar iptal de **204** döner.

Spring Boot ve Spring Data JPA ile hasta, reçete ve ilaçlar tek transaction içinde kaydedilir. MapStruct yanıtları oluşturur. `@Version` aynı sürüm üzerinde çakışan yazmaları denetler (**409 / 10008**). Yalnız ilaçlar değiştiğinde de reçete sürümü artırılır.

Oluşturma, güncelleme ve iptal sonuçları `PRESCRIPTION_OPERATION_LOG` tablosuna ayrı bir `REQUIRES_NEW` transaction ile yazılır. Böylece ana işlem geri alınsa da hata kaydı tutulabilir. Log yazılamazsa API sonucu değişmez.

## Business Akışı

![Beş reçete işleminin ve ortak loglama mekanizmasının karar akışları](./servis-aktivite-diagramlari.svg)
