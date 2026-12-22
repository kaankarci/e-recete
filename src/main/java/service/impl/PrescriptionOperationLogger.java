package service.impl;

import dao.PrescriptionOperationLogRepository;
import entity.PrescriptionOperationLog;
import lombok.RequiredArgsConstructor;
import model.enums.OperationResult;
import model.enums.PrescriptionOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PrescriptionOperationLogger {
    private final PrescriptionOperationLogRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logPrescriptionOperation(PrescriptionOperation operation, OperationResult result, Long prescriptionId) {
        repository.save(new PrescriptionOperationLog(operation, result, prescriptionId));
    }
}
