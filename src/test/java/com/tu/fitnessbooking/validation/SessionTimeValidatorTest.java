package com.tu.fitnessbooking.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class SessionTimeValidatorTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();

    private final Validator validator = FACTORY.getValidator();

    @ValidSessionTime
    record Times(LocalDateTime startsAt, LocalDateTime endsAt) implements SessionTimeRange {
    }

    @AfterAll
    static void close() {
        FACTORY.close();
    }

    @ParameterizedTest
    @ValueSource(ints = {30, 60, 180})
    void acceptsDurationFrom30To180Minutes(int minutes) {
        assertThat(validator.validate(new Times(START, START.plusMinutes(minutes)))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {-60, 0, 29, 181})
    void rejectsOtherDurations(int minutes) {
        assertThat(validator.validate(new Times(START, START.plusMinutes(minutes)))).hasSize(1);
    }

    @Test
    void leavesMissingTimesToNotNull() {
        assertThat(validator.validate(new Times(null, START))).isEmpty();
    }

}
