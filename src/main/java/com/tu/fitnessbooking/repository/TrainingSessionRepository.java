package com.tu.fitnessbooking.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.TrainingSession;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {

    boolean existsByGymId(Long gymId);

    boolean existsByTrainerId(Long trainerId);

    boolean existsByWorkoutTypeId(Long workoutTypeId);

    @EntityGraph(attributePaths = { "gym", "trainer", "workoutType" })
    Optional<TrainingSession> findWithDetailsById(Long id);

    @Override
    @EntityGraph(attributePaths = { "gym", "trainer", "workoutType" })
    Page<TrainingSession> findAll(Pageable pageable);

}
