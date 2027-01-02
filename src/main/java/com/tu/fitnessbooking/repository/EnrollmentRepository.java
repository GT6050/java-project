package com.tu.fitnessbooking.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.Enrollment;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @EntityGraph(attributePaths = { "member", "trainingSession.gym", "trainingSession.workoutType",
            "membershipCard.cardPlan" })
    Optional<Enrollment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = { "member", "trainingSession.gym", "trainingSession.workoutType",
            "membershipCard.cardPlan" })
    Page<Enrollment> findByMemberId(Long memberId, Pageable pageable);

    @EntityGraph(attributePaths = { "member", "trainingSession.gym", "trainingSession.workoutType",
            "membershipCard.cardPlan" })
    Page<Enrollment> findByTrainingSessionId(Long trainingSessionId, Pageable pageable);

    Optional<Enrollment> findByMemberIdAndTrainingSessionId(Long memberId, Long trainingSessionId);

}
