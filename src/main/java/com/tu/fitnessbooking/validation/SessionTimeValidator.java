package com.tu.fitnessbooking.validation;

import java.time.Duration;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SessionTimeValidator implements ConstraintValidator<ValidSessionTime, SessionTimeRange> {

    private static final Duration MIN_DURATION = Duration.ofMinutes(30);
    private static final Duration MAX_DURATION = Duration.ofMinutes(180);

    @Override
    public boolean isValid(SessionTimeRange value, ConstraintValidatorContext context) {
        // Missing times are reported by @NotNull on the fields
        if (value == null || value.startsAt() == null || value.endsAt() == null) {
            return true;
        }
        Duration duration = Duration.between(value.startsAt(), value.endsAt());
        return duration.compareTo(MIN_DURATION) >= 0 && duration.compareTo(MAX_DURATION) <= 0;
    }

}
