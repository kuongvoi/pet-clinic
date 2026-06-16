package org.springframework.samples.petclinic.mapper;

import org.mapstruct.Mapper;
import org.springframework.samples.petclinic.model.Owner;
import org.springframework.samples.petclinic.rest.dto.VisitOwnerSummaryDto;

@Mapper
public interface VisitOwnerSummaryMapper {
    VisitOwnerSummaryDto toDto(Owner owner);
}
