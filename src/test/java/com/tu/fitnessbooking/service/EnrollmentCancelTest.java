package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.EnrollmentMapper;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EnrollmentCancelTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TrainingSessionRepository sessionRepository;

    @Mock
    private MembershipCardRepository cardRepository;

    private TrainingSession session;
    private MembershipCard card;
    private Enrollment enrollment;

    @BeforeEach
    void setUp() {
        session = session();
        card = card(5L, 7);
        enrollment = enrollment(9L, card);

        when(enrollmentRepository.findLockKeys(9L)).thenReturn(Optional.of(keys(3L, 5L)));
        when(sessionRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(session));
        when(cardRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(card));
        when(enrollmentRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(enrollment));
        when(enrollmentRepository.saveAndFlush(any(Enrollment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void cancelInTimeFreesSpotAndReturnsVisit() {
        EnrollmentResponse response = service(START.minusHours(3)).cancel(9L);

        assertThat(response.status()).isEqualTo(EnrollmentStatus.CANCELLED);
        assertThat(response.cancelledAt()).isEqualTo(START.minusHours(3));
        assertThat(session.getAvailableSpots()).isEqualTo(5);
        assertThat(card.getRemainingVisits()).isEqualTo(8);
    }

    @Test
    void lateCancelFreesSpotButKeepsVisit() {
        EnrollmentResponse response = service(START.minusHours(1)).cancel(9L);

        assertThat(response.status()).isEqualTo(EnrollmentStatus.LATE_CANCELLED);
        assertThat(session.getAvailableSpots()).isEqualTo(5);
        assertThat(card.getRemainingVisits()).isEqualTo(7);
    }

    @Test
    void cancelExactlyAtTheDeadlineIsLate() {
        EnrollmentResponse response = service(START.minusHours(2)).cancel(9L);

        assertThat(response.status()).isEqualTo(EnrollmentStatus.LATE_CANCELLED);
    }

    @Test
    void returnedVisitMakesUsedUpCardActiveAgain() {
        card.setRemainingVisits(0);
        card.setStatus(CardStatus.USED_UP);

        service(START.minusDays(1)).cancel(9L);

        assertThat(card.getRemainingVisits()).isEqualTo(1);
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    void secondCancelIsRejectedAndChangesNothing() {
        enrollment.setStatus(EnrollmentStatus.CANCELLED);

        assertThatThrownBy(() -> service(START.minusHours(3)).cancel(9L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("CANCELLED");
        assertThat(session.getAvailableSpots()).isEqualTo(4);
        assertThat(card.getRemainingVisits()).isEqualTo(7);
        verify(enrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void cancelAfterTheStartIsRejected() {
        assertThatThrownBy(() -> service(START.plusMinutes(5)).cancel(9L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already started");
        assertThat(session.getAvailableSpots()).isEqualTo(4);
    }

    @Test
    void cancelOfUnknownEnrollmentIsNotFound() {
        when(enrollmentRepository.findLockKeys(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service(START.minusHours(3)).cancel(9L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void checkInMarksAttended() {
        EnrollmentResponse response = service(START.minusMinutes(10)).checkIn(9L);

        assertThat(response.status()).isEqualTo(EnrollmentStatus.ATTENDED);
        assertThat(response.checkedInAt()).isEqualTo(START.minusMinutes(10));
        assertThat(session.getAvailableSpots()).isEqualTo(4);
        assertThat(card.getRemainingVisits()).isEqualTo(7);
    }

    @Test
    void checkInTooEarlyIsRejected() {
        assertThatThrownBy(() -> service(START.minusMinutes(20)).checkIn(9L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Check-in");
    }

    @Test
    void checkInAfterTheEndIsRejected() {
        assertThatThrownBy(() -> service(START.plusHours(2)).checkIn(9L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void checkInOfCancelledEnrollmentIsRejected() {
        enrollment.setStatus(EnrollmentStatus.LATE_CANCELLED);

        assertThatThrownBy(() -> service(START).checkIn(9L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void cancelAllForSessionReturnsEveryVisitAndSpot() {
        MembershipCard usedUp = card(6L, 0);
        usedUp.setStatus(CardStatus.USED_UP);
        Enrollment second = enrollment(10L, usedUp);
        when(enrollmentRepository.findCardIds(3L, EnrollmentStatus.ENROLLED)).thenReturn(List.of(5L, 6L));
        when(cardRepository.findByIdForUpdate(6L)).thenReturn(Optional.of(usedUp));
        when(enrollmentRepository.findByTrainingSessionIdAndStatus(3L, EnrollmentStatus.ENROLLED))
                .thenReturn(List.of(enrollment, second));

        // Even an hour before the start the visits come back, because the club cancelled the session
        int cancelled = service(START.minusHours(1)).cancelAllForSession(3L);

        assertThat(cancelled).isEqualTo(2);
        assertThat(session.getAvailableSpots()).isEqualTo(6);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);
        assertThat(second.getCancelledAt()).isEqualTo(START.minusHours(1));
        assertThat(card.getRemainingVisits()).isEqualTo(8);
        assertThat(usedUp.getRemainingVisits()).isEqualTo(1);
        assertThat(usedUp.getStatus()).isEqualTo(CardStatus.ACTIVE);
        verify(cardRepository).findByIdForUpdate(5L);
        verify(cardRepository).findByIdForUpdate(6L);
    }

    @Test
    void cancelAllForSessionWithoutEnrollmentsChangesNothing() {
        when(enrollmentRepository.findCardIds(3L, EnrollmentStatus.ENROLLED)).thenReturn(List.of());
        when(enrollmentRepository.findByTrainingSessionIdAndStatus(3L, EnrollmentStatus.ENROLLED))
                .thenReturn(List.of());

        assertThat(service(START.minusDays(1)).cancelAllForSession(3L)).isZero();
        assertThat(session.getAvailableSpots()).isEqualTo(4);
    }

    @Test
    void expiredCardStaysUsedUpWhenTheVisitComesBack() {
        card.setRemainingVisits(0);
        card.setStatus(CardStatus.USED_UP);
        card.setValidUntil(START.toLocalDate().minusDays(1));

        service(START.minusHours(3)).cancel(9L);

        assertThat(card.getRemainingVisits()).isEqualTo(1);
        assertThat(card.getStatus()).isEqualTo(CardStatus.USED_UP);
    }

    private EnrollmentService service(LocalDateTime now) {
        Clock clock = Clock.fixed(now.atZone(ZONE).toInstant(), ZONE);
        return new EnrollmentService(enrollmentRepository, memberRepository, sessionRepository, cardRepository,
                Mappers.getMapper(EnrollmentMapper.class), new CancellationPolicy(2), clock);
    }

    private EnrollmentRepository.LockKeys keys(Long sessionId, Long cardId) {
        return new EnrollmentRepository.LockKeys() {

            @Override
            public Long getSessionId() {
                return sessionId;
            }

            @Override
            public Long getCardId() {
                return cardId;
            }
        };
    }

    private TrainingSession session() {
        Gym gym = new Gym();
        gym.setName("Center");
        WorkoutType yoga = new WorkoutType();
        yoga.setName("Yoga");
        TrainingSession session = new TrainingSession();
        session.setId(3L);
        session.setGym(gym);
        session.setWorkoutType(yoga);
        session.setStartsAt(START);
        session.setEndsAt(START.plusHours(1));
        session.setCapacity(10);
        session.setAvailableSpots(4);
        return session;
    }

    private MembershipCard card(Long id, int remainingVisits) {
        CardPlan cardPlan = new CardPlan();
        cardPlan.setName("Standard 8");
        cardPlan.setPrice(new BigDecimal("64.00"));
        MembershipCard card = new MembershipCard();
        card.setId(id);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(remainingVisits);
        card.setValidFrom(LocalDate.of(2027, 1, 1));
        card.setValidUntil(LocalDate.of(2027, 1, 31));
        return card;
    }

    private Enrollment enrollment(Long id, MembershipCard card) {
        Member member = new Member();
        member.setId(id + 100);
        member.setFirstName("Ivan");
        member.setLastName("Petrov");
        Enrollment enrollment = new Enrollment();
        enrollment.setId(id);
        enrollment.setMember(member);
        enrollment.setTrainingSession(session);
        enrollment.setMembershipCard(card);
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        return enrollment;
    }

}
