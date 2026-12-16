package com.tu.fitnessbooking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.tu.fitnessbooking.dto.CardPlanRequest;
import com.tu.fitnessbooking.dto.CardPlanResponse;
import com.tu.fitnessbooking.model.CardPlan;

@Mapper
public interface CardPlanMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    CardPlan toEntity(CardPlanRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    void updateEntity(CardPlanRequest request, @MappingTarget CardPlan cardPlan);

    CardPlanResponse toResponse(CardPlan cardPlan);

}
