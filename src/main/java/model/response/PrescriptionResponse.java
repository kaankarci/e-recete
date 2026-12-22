package model.response;

import model.enums.PrescriptionStatus;
import model.dto.MedicationsDto;

import java.time.OffsetDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class PrescriptionResponse {
    private final Long id;
    private final PrescriptionStatus status;
    private final String hospitalCode;
    private final String externalPrescriptionId;
    private final String patientReference;
    private final OffsetDateTime prescribedAt;
    private final String doctorName;
    private final List<MedicationsDto> medications;
}
