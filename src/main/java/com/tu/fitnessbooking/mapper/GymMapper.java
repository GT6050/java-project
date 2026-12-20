package com.tu.fitnessbooking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.tu.fitnessbooking.dto.GymRequest;
import com.tu.fitnessbooking.dto.GymResponse;
import com.tu.fitnessbooking.model.Gym;

@Mapper
public interface GymMapper {

    @Mapping(target = "id", ignore = true)
    Gym toEntity(GymRequest request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(GymRequest request, @MappingTarget Gym gym);

    GymResponse toResponse(Gym gym);

}
