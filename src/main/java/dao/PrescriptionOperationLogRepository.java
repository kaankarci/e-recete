package dao;

import entity.PrescriptionOperationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PrescriptionOperationLogRepository extends JpaRepository<PrescriptionOperationLog, Long> {
}
