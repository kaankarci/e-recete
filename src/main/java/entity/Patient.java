package entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor
public class Patient extends BaseEntity {

    @Column(nullable = false, unique = true)
    private Long identityNumber;

    public Patient(Long identityNumber) {
        this.identityNumber = identityNumber;
    }

    public boolean hasIdentityNumber(Long value) {
        return identityNumber.equals(value);
    }
}
