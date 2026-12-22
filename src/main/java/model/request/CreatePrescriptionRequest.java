package model.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import model.dto.MedicationsDto;

import java.time.OffsetDateTime;
import java.util.List;

@Getter
@Setter
public class CreatePrescriptionRequest {
    @NotBlank
    @Size(max = 255)
    private String hospitalCode;
    @NotBlank
    @Size(max = 255)
    private String externalPrescriptionId;

    private String patientReference;

    @Size(max = 255)
    private String doctorName;

    @NotNull
    @Min(10_000_000_000L)
    @Max(99_999_999_999L)
    private Long patientIdentityNumber;

    private OffsetDateTime prescribedAt;

    @NotNull
    private List<@NotNull @Valid MedicationsDto> medications;

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName == null || doctorName.isBlank() ? null : doctorName.strip();
    }
}
