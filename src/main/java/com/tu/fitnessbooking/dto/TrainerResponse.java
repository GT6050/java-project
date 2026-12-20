package com.tu.fitnessbooking.dto;

import java.time.Instant;
import java.util.List;

public record TrainerResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String bio,
        List<String> workoutTypes,
        Instant createdAt,
        Instant updatedAt) {

}
