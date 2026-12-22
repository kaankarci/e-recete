package model.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PatientMedicationSearchRequest {
    @NotNull
    @Min(10_000_000_000L)
    @Max(99_999_999_999L)
    private Long patientIdentityNumber;
}
