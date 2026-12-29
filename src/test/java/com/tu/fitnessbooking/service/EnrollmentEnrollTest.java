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

import com.tu.fitnessbooking.dto.EnrollmentRequest;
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
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EnrollmentEnrollTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final Clock CLOCK = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);
    private static final LocalDate SESSION_DAY = START.toLocalDate();
    private static final EnrollmentRequest REQUEST = new EnrollmentRequest(1L, 3L);

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TrainingSessionRepository sessionRepository;

    @Mock
    private MembershipCardRepository cardRepository;

    private EnrollmentService enrollmentService;
    private Member member;
    private TrainingSession session;
    private MembershipCard card;

    @BeforeEach
    void setUp() {
        enrollmentService = new EnrollmentService(enrollmentRepository, memberRepository, sessionRepository,
                cardRepository, Mappers.getMapper(EnrollmentMapper.class), new CancellationPolicy(2), CLOCK);
        member = member();
        session = session(5);
        card = card(5L, 8);

        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(sessionRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(session));
        when(enrollmentRepository.findByMemberIdAndTrainingSessionId(1L, 3L)).thenReturn(Optional.empty());
        when(cardRepository.findUsableCardIds(1L, SESSION_DAY)).thenReturn(List.of(5L));
        when(cardRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(card));
        when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(invocation -> {
            Enrollment enrollment = invocation.getArgument(0);
            if (enrollment.getId() == null) {
                enrollment.setId(7L);
            }
            return enrollment;
        });
    }

    @Test
    void enrollTakesOneSpotAndOneVisit() {
        EnrollmentResponse response = enrollmentService.enroll(REQUEST);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(response.membershipCardId()).isEqualTo(5L);
        assertThat(response.gymName()).isEqualTo("Center");
        assertThat(session.getAvailableSpots()).isEqualTo(4);
        assertThat(card.getRemainingVisits()).isEqualTo(7);
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    void lastVisitMarksCardUsedUp() {
        card.setRemainingVisits(1);

        enrollmentService.enroll(REQUEST);

        assertThat(card.getRemainingVisits()).isZero();
        assertThat(card.getStatus()).isEqualTo(CardStatus.USED_UP);
    }

    @Test
    void rejectsFullSession() {
        session.setAvailableSpots(0);

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST))
                .isInstanceOf(ConflictException.class)
                .hasMessage("No free spots");
        verify(enrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsMemberWithoutValidCard() {
        when(cardRepository.findUsableCardIds(1L, SESSION_DAY)).thenReturn(List.of());

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST))
                .isInstanceOf(ConflictException.class)
                .hasMessage("No valid membership card");
        assertThat(session.getAvailableSpots()).isEqualTo(5);
    }

    @Test
    void rejectsCardWhoseLastVisitWasTakenAfterTheQuery() {
        card.setRemainingVisits(0);
        card.setStatus(CardStatus.USED_UP);

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST))
                .isInstanceOf(ConflictException.class)
                .hasMessage("No valid membership card");
    }

    @Test
    void usesNextCardWhenTheFirstIsNoLongerUsable() {
        card.setRemainingVisits(0);
        MembershipCard second = card(6L, 4);
        when(cardRepository.findUsableCardIds(1L, SESSION_DAY)).thenReturn(List.of(5L, 6L));
        when(cardRepository.findByIdForUpdate(6L)).thenReturn(Optional.of(second));

        EnrollmentResponse response = enrollmentService.enroll(REQUEST);

        assertThat(response.membershipCardId()).isEqualTo(6L);
        assertThat(second.getRemainingVisits()).isEqualTo(3);
    }

    @Test
    void rejectsCancelledSession() {
        session.setStatus(SessionStatus.CANCELLED);

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST)).isInstanceOf(ConflictException.class);
        verify(cardRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void rejectsSessionThatHasStarted() {
        session.setStartsAt(NOW);
        session.setEndsAt(NOW.plusHours(1));

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already started");
    }

    @Test
    void rejectsSecondEnrollmentInTheSameSession() {
        when(enrollmentRepository.findByMemberIdAndTrainingSessionId(1L, 3L))
                .thenReturn(Optional.of(enrollment(EnrollmentStatus.ENROLLED)));

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already enrolled");
        assertThat(card.getRemainingVisits()).isEqualTo(8);
    }

    @Test
    void reusesCancelledEnrollment() {
        Enrollment cancelled = enrollment(EnrollmentStatus.LATE_CANCELLED);
        cancelled.setCancelledAt(NOW.minusHours(1));
        when(enrollmentRepository.findByMemberIdAndTrainingSessionId(1L, 3L)).thenReturn(Optional.of(cancelled));

        EnrollmentResponse response = enrollmentService.enroll(REQUEST);

        assertThat(response.id()).isEqualTo(9L);
        assertThat(cancelled.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(cancelled.getCancelledAt()).isNull();
        assertThat(cancelled.getMembershipCard()).isSameAs(card);
        assertThat(session.getAvailableSpots()).isEqualTo(4);
    }

    @Test
    void rejectsThirdEnrollmentOnTheSameDay() {
        when(enrollmentRepository.countForMemberOnDay(1L, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.ATTENDED),
                SESSION_DAY.atStartOfDay(), SESSION_DAY.plusDays(1).atStartOfDay())).thenReturn(2L);

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already has 2 enrollments");
        verify(enrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void allowsSecondEnrollmentOnTheSameDay() {
        when(enrollmentRepository.countForMemberOnDay(1L, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.ATTENDED),
                SESSION_DAY.atStartOfDay(), SESSION_DAY.plusDays(1).atStartOfDay())).thenReturn(1L);

        assertThat(enrollmentService.enroll(REQUEST).status()).isEqualTo(EnrollmentStatus.ENROLLED);
    }

    @Test
    void rejectsUnknownMember() {
        when(memberRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rejectsUnknownSession() {
        when(sessionRepository.findByIdForUpdate(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.enroll(REQUEST)).isInstanceOf(ResourceNotFoundException.class);
    }

    private Member member() {
        Member member = new Member();
        member.setId(1L);
        member.setFirstName("Ivan");
        member.setLastName("Petrov");
        return member;
    }

    private TrainingSession session(int availableSpots) {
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
        session.setAvailableSpots(availableSpots);
        return session;
    }

    private MembershipCard card(Long id, int remainingVisits) {
        CardPlan cardPlan = new CardPlan();
        cardPlan.setName("Standard 8");
        cardPlan.setPrice(new BigDecimal("64.00"));
        MembershipCard card = new MembershipCard();
        card.setId(id);
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(remainingVisits);
        card.setValidFrom(SESSION_DAY.minusDays(10));
        card.setValidUntil(SESSION_DAY.plusDays(20));
        return card;
    }

    private Enrollment enrollment(EnrollmentStatus status) {
        Enrollment enrollment = new Enrollment();
        enrollment.setId(9L);
        enrollment.setMember(member);
        enrollment.setTrainingSession(session);
        enrollment.setMembershipCard(card(4L, 0));
        enrollment.setStatus(status);
        return enrollment;
    }

}
