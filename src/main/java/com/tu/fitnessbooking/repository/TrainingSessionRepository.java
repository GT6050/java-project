package com.tu.fitnessbooking.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.TrainingSession;

import jakarta.persistence.LockModeType;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {

    boolean existsByGymId(Long gymId);

    boolean existsByTrainerId(Long trainerId);

    boolean existsByWorkoutTypeId(Long workoutTypeId);

    boolean existsByTrainerIdAndWorkoutTypeIdNotInAndStatusAndStartsAtAfter(Long trainerId,
            Collection<Long> workoutTypeIds, SessionStatus status, LocalDateTime startsAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TrainingSession s where s.id = :id")
    Optional<TrainingSession> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select count(s) > 0 from TrainingSession s
            where s.trainer.id = :trainerId
              and s.status = SCHEDULED
              and s.startsAt < :endsAt
              and s.endsAt > :startsAt
              and (cast(:excludedId as Long) is null or s.id <> :excludedId)
            """)
    boolean existsOverlapping(@Param("trainerId") Long trainerId, @Param("startsAt") LocalDateTime startsAt,
            @Param("endsAt") LocalDateTime endsAt, @Param("excludedId") Long excludedId);

    // PostgreSQL cannot tell the type of a null parameter without the casts
    @EntityGraph(attributePaths = { "gym", "trainer", "workoutType" })
    @Query("""
            select s from TrainingSession s
            where s.status = SCHEDULED
              and (cast(:city as String) is null or lower(s.gym.city) = lower(cast(:city as String)))
              and (cast(:workoutTypeId as Long) is null or s.workoutType.id = :workoutTypeId)
              and (cast(:trainerId as Long) is null or s.trainer.id = :trainerId)
              and (cast(:from as LocalDateTime) is null or s.startsAt >= :from)
              and (cast(:before as LocalDateTime) is null or s.startsAt < :before)
              and (:onlyAvailable = false or s.availableSpots > 0)
            """)
    Page<TrainingSession> search(@Param("city") String city, @Param("workoutTypeId") Long workoutTypeId,
            @Param("trainerId") Long trainerId, @Param("from") LocalDateTime from,
            @Param("before") LocalDateTime before, @Param("onlyAvailable") boolean onlyAvailable, Pageable pageable);

    @EntityGraph(attributePaths = { "gym", "trainer", "workoutType" })
    Optional<TrainingSession> findWithDetailsById(Long id);

    @Override
    @EntityGraph(attributePaths = { "gym", "trainer", "workoutType" })
    Page<TrainingSession> findAll(Pageable pageable);

}
