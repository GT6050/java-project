package com.tu.fitnessbooking.dto;

import java.time.Instant;
import java.time.LocalDateTime;

import com.tu.fitnessbooking.model.SessionStatus;

public record SessionResponse(
        Long id,
        Long gymId,
        String gymName,
        Long trainerId,
        String trainerName,
        Long workoutTypeId,
        String workoutTypeName,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Integer capacity,
        Integer availableSpots,
        SessionStatus status,
        Instant createdAt,
        Instant updatedAt) {

}
