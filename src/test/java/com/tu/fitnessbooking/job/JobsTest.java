package com.tu.fitnessbooking.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.service.EnrollmentService;
import com.tu.fitnessbooking.service.MembershipCardService;

@ExtendWith(MockitoExtension.class)
class JobsTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 6, 0, 5);
    private static final Clock CLOCK = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private EnrollmentService enrollmentService;

    @Mock
    private MembershipCardRepository cardRepository;

    @Mock
    private MembershipCardService cardService;

    @Test
    void sessionJobCompletesEveryEndedSessionAndGoesOnAfterAFailure() {
        when(enrollmentRepository.findEndedScheduledSessionIds(NOW)).thenReturn(List.of(1L, 2L, 3L));
        when(enrollmentService.completeSession(1L)).thenReturn(true);
        when(enrollmentService.completeSession(2L)).thenThrow(new IllegalStateException("database error"));
        when(enrollmentService.completeSession(3L)).thenReturn(true);

        int completed = new SessionCompletionJob(enrollmentRepository, enrollmentService, CLOCK)
                .completeEndedSessions();

        assertThat(completed).isEqualTo(2);
        verify(enrollmentService).completeSession(3L);
    }

    @Test
    void cardJobExpiresEveryCardPastItsLastDay() {
        when(cardRepository.findExpiredActiveCardIds(NOW.toLocalDate())).thenReturn(List.of(4L, 5L));
        when(cardService.expireCard(4L)).thenReturn(true);
        when(cardService.expireCard(5L)).thenReturn(false);

        int expired = new CardExpiryJob(cardRepository, cardService, CLOCK).expireCards();

        assertThat(expired).isEqualTo(1);
    }

    @Test
    void jobsDoNothingWhenThereIsNothingToChange() {
        when(enrollmentRepository.findEndedScheduledSessionIds(NOW)).thenReturn(List.of());
        when(cardRepository.findExpiredActiveCardIds(NOW.toLocalDate())).thenReturn(List.of());

        assertThat(new SessionCompletionJob(enrollmentRepository, enrollmentService, CLOCK).completeEndedSessions())
                .isZero();
        assertThat(new CardExpiryJob(cardRepository, cardService, CLOCK).expireCards()).isZero();
    }

}
