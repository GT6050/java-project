package com.tu.fitnessbooking.dto;

import java.time.LocalDateTime;

import com.tu.fitnessbooking.validation.SessionTimeRange;
import com.tu.fitnessbooking.validation.ValidSessionTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@ValidSessionTime
public record SessionRequest(
        @NotNull Long gymId,
        @NotNull Long trainerId,
        @NotNull Long workoutTypeId,
        @NotNull LocalDateTime startsAt,
        @NotNull LocalDateTime endsAt,
        @NotNull @Positive Integer capacity) implements SessionTimeRange {

}
