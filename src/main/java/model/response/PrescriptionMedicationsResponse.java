package model.response;

import model.dto.MedicationsDto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
@Builder
public class PrescriptionMedicationsResponse {
    private final Long prescriptionId;
    private final OffsetDateTime prescribedAt;
    private final String doctorName;
    private final List<MedicationsDto> medications;
}
