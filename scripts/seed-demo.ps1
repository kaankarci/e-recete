# Yalnızca yerel demo için sentetik kayıtlar. Adetler doz bilgisi içermez.
$ErrorActionPreference = 'Stop'
$uri = 'http://127.0.0.1:8080/api/prescriptions'
$prescriptions = @(
    @{
        hospitalCode = 'MAVI-VADI'
        externalPrescriptionId = 'DEMO-RX-001'
        patientReference = 'DEMO-HASTA-01'
        patientIdentityNumber = [long]10000000103
        prescribedAt = '2026-01-08T09:15:00+03:00'
        medications = @(
            @{ medicationCode = 'Parasetamol'; quantity = 1 }
        )
    }
    @{
        hospitalCode = 'CAMLI-KOY'
        externalPrescriptionId = 'DEMO-RX-002'
        patientReference = 'DEMO-HASTA-02'
        patientIdentityNumber = [long]10000000105
        prescribedAt = '2026-01-21T14:30:00+03:00'
        medications = @(
            @{ medicationCode = 'Loratadin'; quantity = 2 }
        )
    }
    @{
        hospitalCode = 'GUNES-TEPE'
        externalPrescriptionId = 'DEMO-RX-003'
        patientReference = 'DEMO-HASTA-03'
        patientIdentityNumber = [long]10000000107
        prescribedAt = '2026-02-03T10:45:00+03:00'
        medications = @(
            @{ medicationCode = 'Dekspantenol'; quantity = 1 }
        )
    }
    @{
        hospitalCode = 'CAMLI-KOY'
        externalPrescriptionId = 'DEMO-RX-004'
        patientReference = 'DEMO-HASTA-01'
        patientIdentityNumber = [long]10000000103
        prescribedAt = '2026-02-17T16:20:00+03:00'
        medications = @(
            @{ medicationCode = 'Sodyum klorür'; quantity = 2 }
        )
    }
    @{
        hospitalCode = 'MAVI-VADI'
        externalPrescriptionId = 'DEMO-RX-005'
        patientReference = 'DEMO-HASTA-03'
        patientIdentityNumber = [long]10000000107
        prescribedAt = '2026-03-05T11:10:00+03:00'
        medications = @(
            @{ medicationCode = 'Setirizin'; quantity = 1 }
        )
    }
    @{
        hospitalCode = 'GUNES-TEPE'
        externalPrescriptionId = 'DEMO-RX-006'
        patientReference = 'DEMO-HASTA-02'
        patientIdentityNumber = [long]10000000105
        prescribedAt = '2026-03-24T13:40:00+03:00'
        medications = @(
            @{ medicationCode = 'İbuprofen'; quantity = 1 }
        )
    }
    @{
        hospitalCode = 'MAVI-VADI'
        externalPrescriptionId = 'DEMO-RX-007'
        patientReference = 'DEMO-HASTA-01'
        patientIdentityNumber = [long]10000000103
        doctorName = 'Dr. Demo Bir'
        prescribedAt = '2026-04-06T09:20:00+03:00'
        medications = @(
            @{ medicationCode = 'Parasetamol'; quantity = 1 }
        )
    }
    @{
        hospitalCode = 'GUNES-TEPE'
        externalPrescriptionId = 'DEMO-RX-008'
        patientReference = 'DEMO-HASTA-02'
        patientIdentityNumber = [long]10000000105
        doctorName = 'Dr. Demo İki'
        prescribedAt = '2026-04-15T11:30:00+03:00'
        medications = @(
            @{ medicationCode = 'Loratadin'; quantity = 1 }
        )
    }
)

foreach ($prescription in $prescriptions) {
    $key = $prescription.externalPrescriptionId
    $json = ConvertTo-Json -InputObject $prescription -Depth 5
    $request = @{
        Uri = $uri
        Method = 'Post'
        Body = [System.Text.Encoding]::UTF8.GetBytes($json)
        ContentType = 'application/json; charset=utf-8'
        TimeoutSec = 15
        MaximumRedirection = 0
        UseBasicParsing = $true
    }
    try {
        $response = Invoke-WebRequest @request
    } catch {
        $status = [int]$_.Exception.Response.StatusCode
        if ($status -eq 409) {
            throw "$key için HTTP 409. Aynı anahtarla farklı içerik kayıtlı. Mevcut kayıt değiştirilmedi."
        }
        if (!$status) {
            throw "$key gönderilemedi. Uygulamanın 127.0.0.1:8080 üzerinde çalıştığından emin olun."
        }
        throw "$key gönderilemedi (HTTP $status). İşlem durduruldu."
    }
    switch ([int]$response.StatusCode) {
        201 { Write-Host "$key oluşturuldu (201)." }
        200 { Write-Host "$key zaten kayıtlı (200)." }
        default { throw "$key için beklenmeyen HTTP yanıtı $($response.StatusCode)." }
    }
}
