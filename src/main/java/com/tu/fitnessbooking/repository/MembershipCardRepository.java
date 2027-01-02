package com.tu.fitnessbooking.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tu.fitnessbooking.model.MembershipCard;

import jakarta.persistence.LockModeType;

public interface MembershipCardRepository extends JpaRepository<MembershipCard, Long> {

    boolean existsByMemberId(Long memberId);

    boolean existsByCardPlanId(Long cardPlanId);

    @EntityGraph(attributePaths = { "member", "cardPlan" })
    List<MembershipCard> findByMemberIdOrderByValidUntilDesc(Long memberId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from MembershipCard c where c.id = :id")
    Optional<MembershipCard> findByIdForUpdate(@Param("id") Long id);

    // Only ids, so that the card is first loaded by findByIdForUpdate and its fields are read after the lock
    @Query("""
            select c.id from MembershipCard c
            where c.member.id = :memberId
              and c.status = ACTIVE
              and c.remainingVisits > 0
              and c.validFrom <= :day
              and c.validUntil >= :day
            order by c.validUntil, c.id
            """)
    List<Long> findUsableCardIds(@Param("memberId") Long memberId, @Param("day") LocalDate day);

    @Query("select c.id from MembershipCard c where c.status = ACTIVE and c.validUntil < :today order by c.id")
    List<Long> findExpiredActiveCardIds(@Param("today") LocalDate today);

}
