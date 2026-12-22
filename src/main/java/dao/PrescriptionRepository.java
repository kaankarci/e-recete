package dao;

import entity.Patient;
import entity.Prescription;
import model.enums.PrescriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    @Query("""
            select p from Prescription p
            left join fetch p.medications
            left join fetch p.patient
            where p.hospitalCode = :hospitalCode
              and p.externalPrescriptionId = :externalPrescriptionId
            """)
    Optional<Prescription> findByHospitalCodeAndExternalPrescriptionId(
            @Param("hospitalCode") String hospitalCode,
            @Param("externalPrescriptionId") String externalPrescriptionId);

    @Query("""
            select p from Prescription p
            left join fetch p.medications
            where p.id = :id
              and p.status = :status
            """)
    Prescription findWithMedicationsByIdAndStatus(@Param("id") Long id, @Param("status") PrescriptionStatus status);

    boolean existsByIdAndStatus(Long id, PrescriptionStatus status);

    @Query("""
            select p from Prescription p
            left join fetch p.medications
            where p.patient = :patient
              and p.status = :status
            order by p.id desc
            """)
    List<Prescription> findAllByPatientAndStatusOrderByIdDesc(@Param("patient") Patient patient,
                                                             @Param("status") PrescriptionStatus status);
}
