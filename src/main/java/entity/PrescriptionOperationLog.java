package entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import model.enums.OperationResult;
import model.enums.PrescriptionOperation;

import java.time.Instant;

@Entity
@Table(name = "prescription_operation_log")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrescriptionOperationLog extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false)
    private PrescriptionOperation operation;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_result", nullable = false)
    private OperationResult result;

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt;

    @Column(name = "prescription_id")
    private Long prescriptionId;

    public PrescriptionOperationLog(PrescriptionOperation operation, OperationResult result, Long prescriptionId) {
        this.operation = operation;
        this.result = result;
        this.prescriptionId = prescriptionId;
        this.loggedAt = Instant.now();
    }
}
