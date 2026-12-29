package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.fitnessbooking.mapper.EnrollmentMapper;
import com.tu.fitnessbooking.mapper.MembershipCardMapper;
import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

@ExtendWith(MockitoExtension.class)
class EnrollmentCompletionTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 6);

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TrainingSessionRepository sessionRepository;

    @Mock
    private MembershipCardRepository cardRepository;

    @Mock
    private CardPlanRepository cardPlanRepository;

    @Test
    void completeSessionMarksMembersWhoDidNotComeAsNoShow() {
        TrainingSession session = session();
        Enrollment absent = enrollment(EnrollmentStatus.ENROLLED, 7);
        when(sessionRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(session));
        when(enrollmentRepository.findByTrainingSessionIdAndStatus(3L, EnrollmentStatus.ENROLLED))
                .thenReturn(List.of(absent));

        boolean completed = enrollmentService(START.plusHours(1)).completeSession(3L);

        assertThat(completed).isTrue();
        assertThat(session.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(absent.getStatus()).isEqualTo(EnrollmentStatus.NO_SHOW);
        assertThat(absent.getMembershipCard().getRemainingVisits()).isEqualTo(7);
    }

    @Test
    void completeSessionLeavesSessionThatHasNotEnded() {
        TrainingSession session = session();
        when(sessionRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(session));

        assertThat(enrollmentService(START.plusMinutes(30)).completeSession(3L)).isFalse();
        assertThat(session.getStatus()).isEqualTo(SessionStatus.SCHEDULED);
        verify(enrollmentRepository, never()).findByTrainingSessionIdAndStatus(any(), any());
    }

    @Test
    void completeSessionLeavesCancelledSession() {
        TrainingSession session = session();
        session.setStatus(SessionStatus.CANCELLED);
        when(sessionRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(session));

        assertThat(enrollmentService(START.plusDays(1)).completeSession(3L)).isFalse();
        assertThat(session.getStatus()).isEqualTo(SessionStatus.CANCELLED);
    }

    @Test
    void expireCardMarksActiveCardPastItsLastDay() {
        MembershipCard card = card(CardStatus.ACTIVE, TODAY.minusDays(1));
        when(cardRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(card));

        assertThat(cardService().expireCard(5L)).isTrue();
        assertThat(card.getStatus()).isEqualTo(CardStatus.EXPIRED);
    }

    @Test
    void expireCardLeavesCardValidToday() {
        MembershipCard card = card(CardStatus.ACTIVE, TODAY);
        when(cardRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(card));

        assertThat(cardService().expireCard(5L)).isFalse();
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    void expireCardLeavesUsedUpCard() {
        MembershipCard card = card(CardStatus.USED_UP, TODAY.minusDays(3));
        when(cardRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(card));

        assertThat(cardService().expireCard(5L)).isFalse();
        assertThat(card.getStatus()).isEqualTo(CardStatus.USED_UP);
    }

    private EnrollmentService enrollmentService(LocalDateTime now) {
        return new EnrollmentService(enrollmentRepository, memberRepository, sessionRepository, cardRepository,
                Mappers.getMapper(EnrollmentMapper.class), new CancellationPolicy(2), clockAt(now));
    }

    private MembershipCardService cardService() {
        return new MembershipCardService(cardRepository, memberRepository, cardPlanRepository,
                Mappers.getMapper(MembershipCardMapper.class), clockAt(TODAY.atTime(0, 5)));
    }

    private Clock clockAt(LocalDateTime now) {
        return Clock.fixed(now.atZone(ZONE).toInstant(), ZONE);
    }

    private TrainingSession session() {
        TrainingSession session = new TrainingSession();
        session.setId(3L);
        session.setStartsAt(START);
        session.setEndsAt(START.plusHours(1));
        session.setCapacity(10);
        session.setAvailableSpots(9);
        return session;
    }

    private MembershipCard card(CardStatus status, LocalDate validUntil) {
        MembershipCard card = new MembershipCard();
        card.setId(5L);
        card.setStatus(status);
        card.setRemainingVisits(status == CardStatus.USED_UP ? 0 : 3);
        card.setValidFrom(validUntil.minusDays(30));
        card.setValidUntil(validUntil);
        card.setPricePaid(new BigDecimal("64.00"));
        return card;
    }

    private Enrollment enrollment(EnrollmentStatus status, int remainingVisits) {
        MembershipCard card = card(CardStatus.ACTIVE, TODAY.plusDays(10));
        card.setRemainingVisits(remainingVisits);
        Enrollment enrollment = new Enrollment();
        enrollment.setStatus(status);
        enrollment.setMembershipCard(card);
        return enrollment;
    }

}
