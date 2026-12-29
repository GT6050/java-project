package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class CancellationPolicyTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);
    private static final LocalDateTime END = START.plusHours(1);

    private final CancellationPolicy policy = new CancellationPolicy(2);

    @Test
    void returnsVisitOnlyWhenCancelledMoreThanTheDeadlineBefore() {
        assertThat(policy.returnsVisit(START.minusHours(3), START)).isTrue();
        assertThat(policy.returnsVisit(START.minusHours(2).minusMinutes(1), START)).isTrue();
        assertThat(policy.returnsVisit(START.minusHours(2), START)).isFalse();
        assertThat(policy.returnsVisit(START.minusMinutes(30), START)).isFalse();
    }

    @Test
    void deadlineComesFromTheSetting() {
        CancellationPolicy longer = new CancellationPolicy(24);

        assertThat(longer.returnsVisit(START.minusHours(3), START)).isFalse();
        assertThat(longer.returnsVisit(START.minusHours(25), START)).isTrue();
    }

    @Test
    void checkInIsOpenFromFifteenMinutesBeforeTheStartUntilTheEnd() {
        assertThat(policy.allowsCheckIn(START.minusMinutes(16), START, END)).isFalse();
        assertThat(policy.allowsCheckIn(START.minusMinutes(15), START, END)).isTrue();
        assertThat(policy.allowsCheckIn(START.plusMinutes(30), START, END)).isTrue();
        assertThat(policy.allowsCheckIn(END, START, END)).isTrue();
        assertThat(policy.allowsCheckIn(END.plusMinutes(1), START, END)).isFalse();
    }

}
