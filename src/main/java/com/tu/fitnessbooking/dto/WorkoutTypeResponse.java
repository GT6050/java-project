package com.tu.fitnessbooking.dto;

import java.time.Instant;

import com.tu.fitnessbooking.model.WorkoutLevel;

public record WorkoutTypeResponse(
        Long id,
        String name,
        String description,
        WorkoutLevel level,
        Instant createdAt,
        Instant updatedAt) {

}
