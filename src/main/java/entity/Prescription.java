package entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import model.enums.PrescriptionStatus;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_prescription_business_key",
        columnNames = {"hospital_code", "external_prescription_id"}))
@NoArgsConstructor
public class Prescription extends BaseEntity {
    @Version
    @Setter(AccessLevel.NONE)
    @ColumnDefault("0")
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "hospital_code")
    private String hospitalCode;

    @Column(name = "external_prescription_id")
    private String externalPrescriptionId;

    @Column(name = "patient_reference")
    private String patientReference;

    @Column(name = "doctor_name")
    private String doctorName;

    private OffsetDateTime prescribedAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @ColumnDefault("'ACTIVE'")
    @Column(name = "status", nullable = false)
    private PrescriptionStatus status = PrescriptionStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @OneToMany(mappedBy = "prescription", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private List<Medication> medications = new ArrayList<>();
}
