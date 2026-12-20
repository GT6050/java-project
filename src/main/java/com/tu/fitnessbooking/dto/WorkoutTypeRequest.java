package com.tu.fitnessbooking.dto;

import com.tu.fitnessbooking.model.WorkoutLevel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkoutTypeRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        @NotNull WorkoutLevel level) {

}
