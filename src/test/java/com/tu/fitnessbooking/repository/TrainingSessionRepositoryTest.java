package com.tu.fitnessbooking.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.config.JpaAuditingConfig;
import com.tu.fitnessbooking.dto.TopTrainerResponse;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;

import jakarta.persistence.LockModeType;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class TrainingSessionRepositoryTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);

    @Autowired
    private TrainingSessionRepository sessionRepository;

    @Autowired
    private WorkoutTypeRepository workoutTypeRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Gym gym;
    private Trainer trainer;
    private WorkoutType yoga;

    @BeforeEach
    void setUp() {
        gym = new Gym();
        gym.setName("Center");
        gym.setAddress("1 Vitosha Blvd");
        gym.setCity("Sofia");
        gym.setMaxCapacity(20);
        entityManager.persist(gym);

        yoga = workoutType("Yoga");
        entityManager.persist(yoga);

        trainer = new Trainer();
        trainer.setFirstName("Ivan");
        trainer.setLastName("Petrov");
        trainer.setEmail("ivan@example.com");
        trainer.setWorkoutTypes(Set.of(yoga));
        entityManager.persist(trainer);
    }

    @Test
    void savesScheduledSessionWithRelations() {
        TrainingSession saved = sessionRepository.saveAndFlush(session(START, START.plusHours(1), 10, 10));
        entityManager.clear();

        TrainingSession found = sessionRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(SessionStatus.SCHEDULED);
        assertThat(found.getVersion()).isZero();
        assertThat(found.getGym().getName()).isEqualTo("Center");
        assertThat(found.getTrainer().getWorkoutTypes()).extracting(WorkoutType::getName).containsExactly("Yoga");
    }

    @Test
    void rejectsEndBeforeStart() {
        TrainingSession invalid = session(START, START.minusMinutes(30), 10, 10);

        assertThatThrownBy(() -> sessionRepository.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsMoreSpotsThanCapacity() {
        TrainingSession invalid = session(START, START.plusHours(1), 10, 11);

        assertThatThrownBy(() -> sessionRepository.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsDuplicateWorkoutTypeName() {
        WorkoutType duplicate = workoutType("Yoga");

        assertThatThrownBy(() -> workoutTypeRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest(name = "{0} to {1} min: {2}")
    @CsvSource({
            "-30, 30, true",
            "30, 90, true",
            "15, 45, true",
            "-30, 90, true",
            "0, 60, true",
            "60, 120, false",
            "-60, 0, false"
    })
    void findsOverlappingSessions(int from, int to, boolean expected) {
        TrainingSession saved = sessionRepository.saveAndFlush(session(START, START.plusHours(1), 10, 10));
        LocalDateTime startsAt = START.plusMinutes(from);
        LocalDateTime endsAt = START.plusMinutes(to);

        assertThat(sessionRepository.existsOverlapping(trainer.getId(), startsAt, endsAt, null)).isEqualTo(expected);
        assertThat(sessionRepository.existsOverlapping(trainer.getId(), startsAt, endsAt, saved.getId())).isFalse();
        assertThat(sessionRepository.existsOverlapping(trainer.getId() + 1, startsAt, endsAt, null)).isFalse();
    }

    @Test
    void ignoresCancelledSessionsInOverlapCheck() {
        TrainingSession cancelled = session(START, START.plusHours(1), 10, 10);
        cancelled.setStatus(SessionStatus.CANCELLED);
        sessionRepository.saveAndFlush(cancelled);

        assertThat(sessionRepository.existsOverlapping(trainer.getId(), START, START.plusHours(1), null)).isFalse();
    }

    @Test
    void findsUpcomingSessionsOfRemovedWorkoutTypes() {
        sessionRepository.saveAndFlush(session(START, START.plusHours(1), 10, 10));

        assertThat(hasUpcomingOutside(Set.of(yoga.getId() + 1), START.minusDays(1))).isTrue();
        assertThat(hasUpcomingOutside(Set.of(yoga.getId()), START.minusDays(1))).isFalse();
        assertThat(hasUpcomingOutside(Set.of(yoga.getId() + 1), START.plusDays(1))).isFalse();
    }

    @Test
    void locksSessionById() {
        TrainingSession saved = sessionRepository.saveAndFlush(session(START, START.plusHours(1), 10, 10));
        entityManager.clear();

        TrainingSession locked = sessionRepository.findByIdForUpdate(saved.getId()).orElseThrow();
        assertThat(entityManager.getEntityManager().getLockMode(locked)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    @Test
    void searchAppliesEveryFilter() {
        Gym plovdivGym = new Gym();
        plovdivGym.setName("Plovdiv");
        plovdivGym.setAddress("15 Ivan Vazov St");
        plovdivGym.setCity("Plovdiv");
        plovdivGym.setMaxCapacity(20);
        entityManager.persist(plovdivGym);
        WorkoutType pilates = workoutType("Pilates");
        entityManager.persist(pilates);
        Trainer maria = new Trainer();
        maria.setFirstName("Maria");
        maria.setLastName("Ivanova");
        maria.setEmail("maria@example.com");
        maria.setWorkoutTypes(Set.of(pilates));
        entityManager.persist(maria);

        TrainingSession full = session(START, START.plusHours(1), 10, 0);
        TrainingSession other = session(START.plusDays(1), START.plusDays(1).plusHours(1), 10, 4);
        other.setGym(plovdivGym);
        other.setWorkoutType(pilates);
        other.setTrainer(maria);
        TrainingSession cancelled = session(START.plusDays(2), START.plusDays(2).plusHours(1), 10, 10);
        cancelled.setStatus(SessionStatus.CANCELLED);
        sessionRepository.saveAllAndFlush(List.of(full, other, cancelled));

        assertThat(search(null, null, null, null, null, false)).containsExactlyInAnyOrder(full, other);
        assertThat(search("sofia", null, null, null, null, false)).containsExactly(full);
        assertThat(search(null, pilates.getId(), null, null, null, false)).containsExactly(other);
        assertThat(search(null, null, trainer.getId(), null, null, false)).containsExactly(full);
        assertThat(search(null, null, null, START.plusDays(1), null, false)).containsExactly(other);
        assertThat(search(null, null, null, null, START.plusDays(1), false)).containsExactly(full);
        assertThat(search(null, null, null, null, null, true)).containsExactly(other);
        assertThat(search("Plovdiv", pilates.getId(), maria.getId(), START, START.plusDays(2), true))
                .containsExactly(other);
        assertThat(search("Sofia", pilates.getId(), null, null, null, false)).isEmpty();
    }

    @Test
    void reportCountsSessionsAndAttendedMembersSeparately() {
        Trainer maria = new Trainer();
        maria.setFirstName("Maria");
        maria.setLastName("Ivanova");
        maria.setEmail("maria@example.com");
        maria.setWorkoutTypes(Set.of(yoga));
        entityManager.persist(maria);

        TrainingSession first = session(START, START.plusHours(1), 10, 6);
        TrainingSession second = session(START.plusDays(1), START.plusDays(1).plusHours(1), 10, 7);
        TrainingSession mariasFirst = session(START, START.plusHours(1), 4, 3);
        TrainingSession mariasSecond = session(START.plusDays(1), START.plusDays(1).plusHours(1), 4, 4);
        TrainingSession mariasThird = session(START.plusDays(1).plusHours(2), START.plusDays(1).plusHours(3), 4, 4);
        TrainingSession afterPeriod = session(START.plusDays(5), START.plusDays(5).plusHours(1), 10, 9);
        List.of(mariasFirst, mariasSecond, mariasThird).forEach(session -> session.setTrainer(maria));
        List.of(first, second, mariasFirst, mariasSecond, mariasThird, afterPeriod)
                .forEach(session -> session.setStatus(SessionStatus.COMPLETED));
        TrainingSession scheduled = session(START.plusHours(2), START.plusHours(3), 10, 9);
        sessionRepository.saveAllAndFlush(
                List.of(first, second, mariasFirst, mariasSecond, mariasThird, afterPeriod, scheduled));

        List<MembershipCard> cards = List.of(card("a"), card("b"), card("c"), card("d"));
        for (MembershipCard card : cards.subList(0, 3)) {
            enroll(card, first, EnrollmentStatus.ATTENDED);
            enroll(card, second, EnrollmentStatus.ATTENDED);
        }
        enroll(cards.get(3), first, EnrollmentStatus.NO_SHOW);
        enroll(cards.get(3), mariasFirst, EnrollmentStatus.ATTENDED);
        enroll(cards.get(3), afterPeriod, EnrollmentStatus.ATTENDED);
        enroll(cards.get(3), scheduled, EnrollmentStatus.ATTENDED);
        entityManager.flush();

        TopTrainerResponse ivanRow = new TopTrainerResponse(trainer.getId(), "Ivan Petrov", 2, 6, 30.0);
        TopTrainerResponse mariaRow = new TopTrainerResponse(maria.getId(), "Maria Ivanova", 3, 1, 8.3);
        LocalDateTime before = START.plusDays(2);
        assertThat(sessionRepository.findTopTrainers(START, before, Limit.of(10))).containsExactly(ivanRow, mariaRow);
        assertThat(sessionRepository.findTopTrainers(START, before, Limit.of(1))).containsExactly(ivanRow);
        assertThat(sessionRepository.findTopTrainers(START.minusDays(2), START, Limit.of(10))).isEmpty();
    }

    private void enroll(MembershipCard card, TrainingSession session, EnrollmentStatus status) {
        Enrollment enrollment = new Enrollment();
        enrollment.setMember(card.getMember());
        enrollment.setMembershipCard(card);
        enrollment.setTrainingSession(session);
        enrollment.setStatus(status);
        entityManager.persist(enrollment);
    }

    private MembershipCard card(String name) {
        Member member = new Member();
        member.setFirstName("Member");
        member.setLastName(name);
        member.setEmail(name + "@example.com");
        entityManager.persist(member);
        CardPlan cardPlan = new CardPlan();
        cardPlan.setName("Plan " + name);
        cardPlan.setVisits(8);
        cardPlan.setValidityDays(30);
        cardPlan.setPrice(new BigDecimal("64.00"));
        entityManager.persist(cardPlan);
        MembershipCard card = new MembershipCard();
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(8);
        card.setValidFrom(START.toLocalDate());
        card.setValidUntil(START.toLocalDate().plusDays(30));
        card.setPricePaid(cardPlan.getPrice());
        return entityManager.persist(card);
    }

    private List<TrainingSession> search(String city, Long workoutTypeId, Long trainerId, LocalDateTime from,
            LocalDateTime before, boolean onlyAvailable) {
        return sessionRepository.search(city, workoutTypeId, trainerId, from, before, onlyAvailable,
                Pageable.ofSize(10)).getContent();
    }

    private boolean hasUpcomingOutside(Set<Long> workoutTypeIds, LocalDateTime now) {
        return sessionRepository.existsByTrainerIdAndWorkoutTypeIdNotInAndStatusAndStartsAtAfter(trainer.getId(),
                workoutTypeIds, SessionStatus.SCHEDULED, now);
    }

    private TrainingSession session(LocalDateTime startsAt, LocalDateTime endsAt, int capacity, int availableSpots) {
        TrainingSession session = new TrainingSession();
        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(yoga);
        session.setStartsAt(startsAt);
        session.setEndsAt(endsAt);
        session.setCapacity(capacity);
        session.setAvailableSpots(availableSpots);
        return session;
    }

    private WorkoutType workoutType(String name) {
        WorkoutType workoutType = new WorkoutType();
        workoutType.setName(name);
        workoutType.setLevel(WorkoutLevel.BEGINNER);
        return workoutType;
    }

}
