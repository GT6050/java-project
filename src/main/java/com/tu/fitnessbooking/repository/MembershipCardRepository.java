package com.tu.fitnessbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.MembershipCard;

public interface MembershipCardRepository extends JpaRepository<MembershipCard, Long> {

    boolean existsByMemberId(Long memberId);

    boolean existsByCardPlanId(Long cardPlanId);

}
