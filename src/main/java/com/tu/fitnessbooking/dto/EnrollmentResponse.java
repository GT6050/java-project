package com.tu.fitnessbooking.dto;

import java.time.Instant;
import java.time.LocalDateTime;

import com.tu.fitnessbooking.model.EnrollmentStatus;

public record EnrollmentResponse(
        Long id,
        EnrollmentStatus status,
        Long memberId,
        String memberName,
        Long sessionId,
        LocalDateTime sessionStartsAt,
        LocalDateTime sessionEndsAt,
        String workoutTypeName,
        String gymName,
        Long membershipCardId,
        String cardPlanName,
        LocalDateTime cancelledAt,
        LocalDateTime checkedInAt,
        Instant createdAt) {

}
