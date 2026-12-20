package com.tu.fitnessbooking.mapper;

import java.util.List;
import java.util.Set;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.tu.fitnessbooking.dto.TrainerRequest;
import com.tu.fitnessbooking.dto.TrainerResponse;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.WorkoutType;

@Mapper
public interface TrainerMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "workoutTypes", ignore = true)
    Trainer toEntity(TrainerRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "workoutTypes", ignore = true)
    void updateEntity(TrainerRequest request, @MappingTarget Trainer trainer);

    TrainerResponse toResponse(Trainer trainer);

    default List<String> workoutTypeNames(Set<WorkoutType> workoutTypes) {
        return workoutTypes.stream().map(WorkoutType::getName).sorted().toList();
    }

}
