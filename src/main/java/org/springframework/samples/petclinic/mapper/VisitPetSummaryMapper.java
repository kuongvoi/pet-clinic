package org.springframework.samples.petclinic.mapper;

import org.mapstruct.Mapper;
import org.springframework.samples.petclinic.model.Pet;
import org.springframework.samples.petclinic.rest.dto.VisitPetSummaryDto;

@Mapper(uses = VisitOwnerSummaryMapper.class)
public interface VisitPetSummaryMapper {
    VisitPetSummaryDto toDto(Pet pet);
}
