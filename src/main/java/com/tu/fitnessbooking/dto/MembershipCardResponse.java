package com.tu.fitnessbooking.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.tu.fitnessbooking.model.CardStatus;

public record MembershipCardResponse(
        Long id,
        Long memberId,
        Long cardPlanId,
        String cardPlanName,
        Integer remainingVisits,
        LocalDate validFrom,
        LocalDate validUntil,
        BigDecimal pricePaid,
        CardStatus status,
        Instant createdAt) {

}
