package com.tu.fitnessbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.TrainingSession;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {

    boolean existsByGymId(Long gymId);

    boolean existsByTrainerId(Long trainerId);

    boolean existsByWorkoutTypeId(Long workoutTypeId);

}
