package service.impl;

import dao.PatientRepository;
import dao.PrescriptionRepository;
import entity.Medication;
import entity.Patient;
import entity.Prescription;
import exception.OperationResultException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import model.dto.MedicationsDto;
import model.enums.ErrorMessages;
import model.enums.PrescriptionOperation;
import model.enums.PrescriptionStatus;
import model.mapper.PrescriptionMapper;
import model.request.CreatePrescriptionRequest;
import model.request.UpdatePrescriptionRequest;
import model.response.PrescriptionCreationResponse;
import model.response.PrescriptionMedicationsResponse;
import model.response.PrescriptionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import service.PrescriptionService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PrescriptionServiceImpl implements PrescriptionService {
    private final PrescriptionRepository repository;
    private final PatientRepository patients;
    private final PrescriptionMapper mapper;
    private final EntityManager entityManager;

    @Override
    @Transactional
    @LogOperation(PrescriptionOperation.CREATE)
    public PrescriptionCreationResponse createPrescription(CreatePrescriptionRequest request) {
        Optional<Prescription> existing = repository.findByHospitalCodeAndExternalPrescriptionId(
                request.getHospitalCode(), request.getExternalPrescriptionId());
        if (existing.isEmpty()) {
            return insert(request);
        }

        Prescription saved = existing.get();
        if (!PrescriptionContentMatcher.matches(saved, request)) {
            throw new OperationResultException(ErrorMessages.CREATE_ERROR);
        }
        return new PrescriptionCreationResponse(saved.getId(), Boolean.FALSE);
    }

    @Override
    @Transactional
    @LogOperation(PrescriptionOperation.UPDATE)
    public PrescriptionResponse updatePrescription(@LogPrescriptionId Long id, UpdatePrescriptionRequest request) {
        Prescription prescription = repository.findWithMedicationsByIdAndStatus(id, PrescriptionStatus.ACTIVE);
        if (Objects.isNull(prescription)) {
            if (repository.existsByIdAndStatus(id, PrescriptionStatus.CANCELLED)) {
                throw new OperationResultException(ErrorMessages.PRESCRIPTION_CANCELLED);
            }
            throw new OperationResultException(ErrorMessages.PRESCRIPTION_NOT_FOUND);
        }

        mapper.update(request, prescription);
        if (request.getMedications() != null) {
            entityManager.lock(prescription, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
            replaceMedications(prescription, request.getMedications());
        }
        return mapper.toResponse(prescription);
    }


    @Override
    @Transactional
    public PrescriptionResponse findPrescriptionById(Long id) {
        Prescription prescription = repository.findWithMedicationsByIdAndStatus(id, PrescriptionStatus.ACTIVE);
        if (Objects.isNull(prescription)) {
            throw new OperationResultException(ErrorMessages.PRESCRIPTION_NOT_FOUND);
        }
        return mapper.toResponse(prescription);
    }

    @Override
    @Transactional
    @LogOperation(PrescriptionOperation.CANCEL)
    public boolean cancelPrescription(@LogPrescriptionId Long id) {
        Prescription prescription = repository.findById(id)
                .orElseThrow(() -> new OperationResultException(ErrorMessages.PRESCRIPTION_NOT_FOUND));
        if (!PrescriptionStatus.CANCELLED.equals(prescription.getStatus())) {
            prescription.setStatus(PrescriptionStatus.CANCELLED);
        }
        return true;
    }

    @Override
    @Transactional
    public List<PrescriptionMedicationsResponse> findMedicationsByPatientIdentityNumber(Long identityNumber) {
        Patient patient = patients.findByIdentityNumber(identityNumber)
                .orElseThrow(() -> new OperationResultException(ErrorMessages.PATIENT_NOT_FOUND));
        List<Prescription> prescriptions = repository.findAllByPatientAndStatusOrderByIdDesc(
                patient, PrescriptionStatus.ACTIVE);
        if (prescriptions.isEmpty()) {
            throw new OperationResultException(ErrorMessages.NO_ACTIVE_PRESCRIPTION);
        }
        return prescriptions.stream().map(mapper::toMedicationGroup).toList();
    }

    private PrescriptionCreationResponse insert(CreatePrescriptionRequest request) {
        Prescription prescription = mapper.toEntity(request);
        prescription.setPatient(resolvePatient(request.getPatientIdentityNumber()));
        replaceMedications(prescription, request.getMedications());
        Prescription saved = repository.saveAndFlush(prescription);
        return new PrescriptionCreationResponse(saved.getId(), Boolean.TRUE);
    }

    private Patient resolvePatient(Long identityNumber) {
        Optional<Patient> existing = patients.findByIdentityNumber(identityNumber);
        if (existing.isPresent()) {
            return existing.get();
        }
        Patient patient = new Patient(identityNumber);
        return patients.saveAndFlush(patient);
    }

    private void replaceMedications(Prescription prescription, List<MedicationsDto> items) {
        List<Medication> medications = prescription.getMedications();
        medications.clear();
        for (MedicationsDto item : items) {
            medications.add(new Medication(prescription, item.getMedicationCode(), item.getQuantity()));
        }
    }

}
