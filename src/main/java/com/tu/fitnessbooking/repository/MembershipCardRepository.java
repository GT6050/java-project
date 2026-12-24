package com.tu.fitnessbooking.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.MembershipCard;

public interface MembershipCardRepository extends JpaRepository<MembershipCard, Long> {

    boolean existsByMemberId(Long memberId);

    boolean existsByCardPlanId(Long cardPlanId);

    @EntityGraph(attributePaths = { "member", "cardPlan" })
    List<MembershipCard> findByMemberIdOrderByValidUntilDesc(Long memberId);

}
