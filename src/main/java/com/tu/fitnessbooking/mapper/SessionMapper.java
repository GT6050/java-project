package com.tu.fitnessbooking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.tu.fitnessbooking.dto.SessionResponse;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;

@Mapper
public interface SessionMapper {

    @Mapping(target = "gymId", source = "gym.id")
    @Mapping(target = "gymName", source = "gym.name")
    @Mapping(target = "trainerId", source = "trainer.id")
    @Mapping(target = "trainerName", source = "trainer")
    @Mapping(target = "workoutTypeId", source = "workoutType.id")
    @Mapping(target = "workoutTypeName", source = "workoutType.name")
    SessionResponse toResponse(TrainingSession session);

    default String fullName(Trainer trainer) {
        return trainer.getFirstName() + " " + trainer.getLastName();
    }

}
