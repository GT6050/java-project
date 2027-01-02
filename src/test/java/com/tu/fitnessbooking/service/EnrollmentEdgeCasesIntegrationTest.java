package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;

import com.tu.fitnessbooking.dto.EnrollmentRequest;
import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

/**
 * The boundaries of the enrollment rules against the real database, with a clock the test moves.
 * No @Transactional on the class, so every call commits like a real request.
 */
@SpringBootTest
@ActiveProfiles("test")
class EnrollmentEdgeCasesIntegrationTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 3, 1, 9, 0);
    private static final MovableClock CLOCK = new MovableClock(ZONE);

    @TestBean
    private Clock clock;

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private TrainingSessionRepository sessionRepository;

    @Autowired
    private MembershipCardRepository cardRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private CardPlanRepository cardPlanRepository;

    @Autowired
    private GymRepository gymRepository;

    @Autowired
    private WorkoutTypeRepository workoutTypeRepository;

    @Autowired
    private TrainerRepository trainerRepository;

    private final List<TrainingSession> sessions = new ArrayList<>();
    private final List<Member> members = new ArrayList<>();
    private final List<MembershipCard> cards = new ArrayList<>();
    private Gym gym;
    private WorkoutType workoutType;
    private Trainer trainer;
    private CardPlan cardPlan;

    static Clock clock() {
        return CLOCK;
    }

    @BeforeEach
    void setUp() {
        CLOCK.setTo(NOW);

        gym = new Gym();
        gym.setName("Edge Gym");
        gym.setAddress("7 Test Street");
        gym.setCity("Varna");
        gym.setMaxCapacity(30);
        gym = gymRepository.save(gym);

        workoutType = new WorkoutType();
        workoutType.setName("Edge Boxing");
        workoutType.setLevel(WorkoutLevel.ADVANCED);
        workoutType = workoutTypeRepository.save(workoutType);

        trainer = new Trainer();
        trainer.setFirstName("Edge");
        trainer.setLastName("Trainer");
        trainer.setEmail("edge.trainer@example.com");
        trainer.setWorkoutTypes(Set.of(workoutType));
        trainer = trainerRepository.save(trainer);

        cardPlan = new CardPlan();
        cardPlan.setName("Edge Plan");
        cardPlan.setVisits(10);
        cardPlan.setValidityDays(30);
        cardPlan.setPrice(new BigDecimal("90.00"));
        cardPlan = cardPlanRepository.save(cardPlan);
    }

    @AfterEach
    void cleanUp() {
        List<Long> sessionIds = sessions.stream().map(TrainingSession::getId).toList();
        enrollmentRepository.deleteAll(enrollmentRepository.findAll().stream()
                .filter(enrollment -> sessionIds.contains(enrollment.getTrainingSession().getId()))
                .toList());
        // By id, because the copies held here have an old @Version after the test changed them
        cardRepository.deleteAllByIdInBatch(cards.stream().map(MembershipCard::getId).toList());
        memberRepository.deleteAll(members);
        sessionRepository.deleteAllByIdInBatch(sessionIds);
        cardPlanRepository.delete(cardPlan);
        trainerRepository.delete(trainer);
        workoutTypeRepository.delete(workoutType);
        gymRepository.delete(gym);
    }

    @Test
    void cancelExactlyTwoHoursBeforeTheStartIsLate() {
        TrainingSession session = session(NOW.plusHours(2));
        Member member = member();
        MembershipCard card = card(member, 5, NOW.toLocalDate().plusDays(20));
        Long enrollmentId = enroll(member, session).id();

        EnrollmentResponse cancelled = enrollmentService.cancel(enrollmentId);

        assertThat(cancelled.status()).isEqualTo(EnrollmentStatus.LATE_CANCELLED);
        assertThat(visitsOf(card)).isEqualTo(4);
        assertThat(spotsOf(session)).isEqualTo(5);
    }

    @Test
    void cancelOneMinuteMoreThanTwoHoursBeforeGivesTheVisitBack() {
        TrainingSession session = session(NOW.plusHours(2).plusMinutes(1));
        Member member = member();
        MembershipCard card = card(member, 5, NOW.toLocalDate().plusDays(20));
        Long enrollmentId = enroll(member, session).id();

        EnrollmentResponse cancelled = enrollmentService.cancel(enrollmentId);

        assertThat(cancelled.status()).isEqualTo(EnrollmentStatus.CANCELLED);
        assertThat(visitsOf(card)).isEqualTo(5);
    }

    @Test
    void checkInExactlyAtTheStartIsAllowed() {
        TrainingSession session = session(NOW.plusHours(1));
        Member member = member();
        card(member, 5, NOW.toLocalDate().plusDays(20));
        Long enrollmentId = enroll(member, session).id();

        CLOCK.setTo(session.getStartsAt());
        EnrollmentResponse attended = enrollmentService.checkIn(enrollmentId);

        assertThat(attended.status()).isEqualTo(EnrollmentStatus.ATTENDED);
        assertThat(attended.checkedInAt()).isEqualTo(session.getStartsAt());
    }

    @Test
    void checkInAfterTheEndIsRejectedAndChangesNothing() {
        TrainingSession session = session(NOW.plusHours(1));
        Member member = member();
        card(member, 5, NOW.toLocalDate().plusDays(20));
        Long enrollmentId = enroll(member, session).id();

        CLOCK.setTo(session.getEndsAt().plusMinutes(1));

        assertThatThrownBy(() -> enrollmentService.checkIn(enrollmentId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Check-in");
        assertThat(statusOf(enrollmentId)).isEqualTo(EnrollmentStatus.ENROLLED);
    }

    @Test
    void cardThatExpiresOnTheSessionDayIsUsed() {
        TrainingSession session = session(NOW.plusDays(3));
        Member member = member();
        MembershipCard lastDay = card(member, 5, session.getStartsAt().toLocalDate());

        EnrollmentResponse enrolled = enroll(member, session);

        assertThat(enrolled.membershipCardId()).isEqualTo(lastDay.getId());
        assertThat(visitsOf(lastDay)).isEqualTo(4);
    }

    @Test
    void cardThatExpiresTheDayBeforeTheSessionIsNotUsed() {
        TrainingSession session = session(NOW.plusDays(3));
        Member member = member();
        MembershipCard dayBefore = card(member, 5, session.getStartsAt().toLocalDate().minusDays(1));

        assertThatThrownBy(() -> enroll(member, session))
                .isInstanceOf(ConflictException.class)
                .hasMessage("No valid membership card");
        assertThat(visitsOf(dayBefore)).isEqualTo(5);
        assertThat(spotsOf(session)).isEqualTo(5);
    }

    @Test
    void cardOfAnotherMemberIsNotUsed() {
        TrainingSession session = session(NOW.plusDays(1));
        Member owner = member();
        MembershipCard ownersCard = card(owner, 5, NOW.toLocalDate().plusDays(20));
        Member withoutCard = member();

        assertThatThrownBy(() -> enroll(withoutCard, session))
                .isInstanceOf(ConflictException.class)
                .hasMessage("No valid membership card");
        assertThat(visitsOf(ownersCard)).isEqualTo(5);
    }

    @Test
    void thirdEnrollmentOnTheSameDayIsRejected() {
        LocalDateTime day = NOW.plusDays(2);
        TrainingSession morning = session(day.withHour(8));
        TrainingSession noon = session(day.withHour(12));
        TrainingSession evening = session(day.withHour(18));
        TrainingSession nextDay = session(day.plusDays(1).withHour(8));
        Member member = member();
        MembershipCard card = card(member, 10, NOW.toLocalDate().plusDays(20));

        enroll(member, morning);
        enroll(member, noon);

        assertThatThrownBy(() -> enroll(member, evening))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already has 2 enrollments");
        assertThat(enroll(member, nextDay).status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(visitsOf(card)).isEqualTo(7);
    }

    @Test
    void cancelledEnrollmentDoesNotCountForTheDailyLimit() {
        LocalDateTime day = NOW.plusDays(2);
        TrainingSession morning = session(day.withHour(8));
        TrainingSession noon = session(day.withHour(12));
        TrainingSession evening = session(day.withHour(18));
        Member member = member();
        card(member, 10, NOW.toLocalDate().plusDays(20));

        Long morningId = enroll(member, morning).id();
        enroll(member, noon);
        enrollmentService.cancel(morningId);

        assertThat(enroll(member, evening).status()).isEqualTo(EnrollmentStatus.ENROLLED);
    }

    @Test
    void enrollingAgainAfterCancelReusesTheSameRecord() {
        TrainingSession session = session(NOW.plusDays(1));
        Member member = member();
        MembershipCard card = card(member, 5, NOW.toLocalDate().plusDays(20));
        Long firstId = enroll(member, session).id();
        enrollmentService.cancel(firstId);

        EnrollmentResponse again = enroll(member, session);

        assertThat(again.id()).isEqualTo(firstId);
        assertThat(again.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(again.cancelledAt()).isNull();
        assertThat(visitsOf(card)).isEqualTo(4);
        assertThat(spotsOf(session)).isEqualTo(4);
    }

    @Test
    void cancellingAnAlreadyCancelledEnrollmentIsRejected() {
        TrainingSession session = session(NOW.plusDays(1));
        Member member = member();
        MembershipCard card = card(member, 5, NOW.toLocalDate().plusDays(20));
        Long enrollmentId = enroll(member, session).id();
        enrollmentService.cancel(enrollmentId);

        assertThatThrownBy(() -> enrollmentService.cancel(enrollmentId))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Enrollment " + enrollmentId + " is CANCELLED");
        assertThat(visitsOf(card)).isEqualTo(5);
        assertThat(spotsOf(session)).isEqualTo(5);
    }

    @Test
    void lastVisitMakesTheCardUsedUpAndATimelyCancelMakesItActiveAgain() {
        TrainingSession session = session(NOW.plusDays(1));
        Member member = member();
        MembershipCard card = card(member, 1, NOW.toLocalDate().plusDays(20));
        Long enrollmentId = enroll(member, session).id();
        assertThat(cardRepository.findById(card.getId()).orElseThrow().getStatus()).isEqualTo(CardStatus.USED_UP);

        enrollmentService.cancel(enrollmentId);

        MembershipCard after = cardRepository.findById(card.getId()).orElseThrow();
        assertThat(after.getRemainingVisits()).isEqualTo(1);
        assertThat(after.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    private EnrollmentResponse enroll(Member member, TrainingSession session) {
        return enrollmentService.enroll(new EnrollmentRequest(member.getId(), session.getId()));
    }

    private int visitsOf(MembershipCard card) {
        return cardRepository.findById(card.getId()).orElseThrow().getRemainingVisits();
    }

    private int spotsOf(TrainingSession session) {
        return sessionRepository.findById(session.getId()).orElseThrow().getAvailableSpots();
    }

    private EnrollmentStatus statusOf(Long enrollmentId) {
        return enrollmentRepository.findById(enrollmentId).orElseThrow().getStatus();
    }

    private TrainingSession session(LocalDateTime startsAt) {
        TrainingSession session = new TrainingSession();
        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(workoutType);
        session.setStartsAt(startsAt);
        session.setEndsAt(startsAt.plusHours(1));
        session.setCapacity(5);
        session.setAvailableSpots(5);
        session = sessionRepository.save(session);
        sessions.add(session);
        return session;
    }

    private Member member() {
        Member member = new Member();
        member.setFirstName("Edge");
        member.setLastName("Member" + (members.size() + 1));
        member.setEmail("edge.member" + (members.size() + 1) + "@example.com");
        member = memberRepository.save(member);
        members.add(member);
        return member;
    }

    private MembershipCard card(Member member, int visits, LocalDate validUntil) {
        MembershipCard card = new MembershipCard();
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(visits);
        card.setValidFrom(NOW.toLocalDate().minusDays(5));
        card.setValidUntil(validUntil);
        card.setPricePaid(cardPlan.getPrice());
        card = cardRepository.save(card);
        cards.add(card);
        return card;
    }

    /** A clock the test can set, so the same context checks times before, at and after a boundary. */
    static final class MovableClock extends Clock {

        private final ZoneId zone;
        private volatile Instant instant;

        MovableClock(ZoneId zone) {
            this.zone = zone;
        }

        void setTo(LocalDateTime time) {
            instant = time.atZone(zone).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId otherZone) {
            return Clock.fixed(instant, otherZone);
        }

        @Override
        public Instant instant() {
            return instant;
        }

    }

}
