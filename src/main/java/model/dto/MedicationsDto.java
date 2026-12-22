package model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MedicationsDto {
    @NotBlank
    @Size(max = 255)
    private String medicationCode;

    @NotNull
    @Positive
    private Integer quantity;
}
