package com.tu.fitnessbooking.service;

import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CancellationPolicy {

    private static final Duration CHECK_IN_OPENS_BEFORE_START = Duration.ofMinutes(15);

    private final Duration cancelDeadline;

    public CancellationPolicy(@Value("${fitness.cancel-deadline-hours}") long cancelDeadlineHours) {
        this.cancelDeadline = Duration.ofHours(cancelDeadlineHours);
    }

    /** The visit is given back only when the member cancels more than the deadline before the start. */
    public boolean returnsVisit(LocalDateTime cancelledAt, LocalDateTime startsAt) {
        return cancelledAt.plus(cancelDeadline).isBefore(startsAt);
    }

    public boolean allowsCheckIn(LocalDateTime now, LocalDateTime startsAt, LocalDateTime endsAt) {
        return !now.isBefore(startsAt.minus(CHECK_IN_OPENS_BEFORE_START)) && !now.isAfter(endsAt);
    }

}
