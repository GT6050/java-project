package com.tu.fitnessbooking.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.EnrollmentStatus;

import jakarta.persistence.LockModeType;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollment e where e.id = :id")
    Optional<Enrollment> findByIdForUpdate(@Param("id") Long id);

    // Only the ids, so the session and the card can be locked before the enrollment is loaded
    @Query("""
            select e.trainingSession.id as sessionId, e.membershipCard.id as cardId
            from Enrollment e where e.id = :id
            """)
    Optional<LockKeys> findLockKeys(@Param("id") Long id);

    @Query("""
            select distinct c.id from Enrollment e join e.membershipCard c
            where e.trainingSession.id = :sessionId and e.status = :status
            order by c.id
            """)
    List<Long> findCardIds(@Param("sessionId") Long sessionId, @Param("status") EnrollmentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Enrollment> findByTrainingSessionIdAndStatus(Long trainingSessionId, EnrollmentStatus status);

    // A range on starts_at instead of a date function, so the same query works on PostgreSQL and H2
    @Query("""
            select count(e) from Enrollment e
            where e.member.id = :memberId
              and e.status in :statuses
              and e.trainingSession.startsAt >= :dayStart
              and e.trainingSession.startsAt < :nextDayStart
            """)
    long countForMemberOnDay(@Param("memberId") Long memberId, @Param("statuses") Collection<EnrollmentStatus> statuses,
            @Param("dayStart") LocalDateTime dayStart, @Param("nextDayStart") LocalDateTime nextDayStart);

    @Query("""
            select s.id from TrainingSession s
            where s.status = SCHEDULED and s.endsAt <= :now
            order by s.id
            """)
    List<Long> findEndedScheduledSessionIds(@Param("now") LocalDateTime now);

    interface LockKeys {

        Long getSessionId();

        Long getCardId();

    }

}
