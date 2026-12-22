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
public class UpdatePrescriptionRequest {
    @Size(max = 255)
    private String doctorName;

    private OffsetDateTime prescribedAt;

    private List<@NotNull @Valid MedicationsDto> medications;
}
