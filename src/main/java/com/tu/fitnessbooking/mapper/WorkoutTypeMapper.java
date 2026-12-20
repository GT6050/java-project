package com.tu.fitnessbooking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.tu.fitnessbooking.dto.WorkoutTypeRequest;
import com.tu.fitnessbooking.dto.WorkoutTypeResponse;
import com.tu.fitnessbooking.model.WorkoutType;

@Mapper
public interface WorkoutTypeMapper {

    @Mapping(target = "id", ignore = true)
    WorkoutType toEntity(WorkoutTypeRequest request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(WorkoutTypeRequest request, @MappingTarget WorkoutType workoutType);

    WorkoutTypeResponse toResponse(WorkoutType workoutType);

}
