package model.mapper;

import entity.Prescription;
import model.request.CreatePrescriptionRequest;
import model.request.UpdatePrescriptionRequest;
import model.response.PrescriptionMedicationsResponse;
import model.response.PrescriptionResponse;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PrescriptionMapper {

    @Mapping(target = "status", ignore = true)
    @Mapping(target = "patient", ignore = true)
    @Mapping(target = "medications", ignore = true)
    Prescription toEntity(CreatePrescriptionRequest request);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "doctorName", source = "doctorName")
    @Mapping(target = "prescribedAt", source = "prescribedAt")
    void update(UpdatePrescriptionRequest request, @MappingTarget Prescription prescription);

    PrescriptionResponse toResponse(Prescription prescription);

    @Mapping(target = "prescriptionId", source = "id")
    PrescriptionMedicationsResponse toMedicationGroup(Prescription prescription);
}
