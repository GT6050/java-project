package com.tu.fitnessbooking.seeder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.config.JpaAuditingConfig;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class SeederTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-04T08:00:00Z"), ZoneId.of("Europe/Sofia"));
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 4);

    @Autowired
    private CardPlanRepository cardPlanRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MembershipCardRepository cardRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private TrainingSessionRepository sessionRepository;

    @Autowired
    private TestEntityManager entityManager;

    private MemberDataSeeder memberDataSeeder;
    private EnrollmentSeeder enrollmentSeeder;

    @BeforeEach
    void setUp() {
        memberDataSeeder = new MemberDataSeeder(cardPlanRepository, memberRepository, cardRepository, CLOCK);
        enrollmentSeeder = new EnrollmentSeeder(enrollmentRepository, cardRepository, sessionRepository, CLOCK);
    }

    @Test
    void addsMembersCardPlansAndCardsOnlyOnce() {
        memberDataSeeder.run(null);
        memberDataSeeder.run(null);

        assertThat(cardPlanRepository.count()).isEqualTo(4);
        assertThat(memberRepository.count()).isEqualTo(12);
        List<MembershipCard> cards = cardRepository.findAll();
        assertThat(cards).hasSize(10);
        assertThat(cards).anyMatch(card -> card.getRemainingVisits() == 1 && card.getValidUntil().isAfter(TODAY.plusDays(7)));
        assertThat(cards).anyMatch(card -> card.getValidUntil().equals(TODAY.plusDays(2)));
        assertThat(cards).allMatch(card -> !card.getValidUntil().isBefore(TODAY));
    }

    @Test
    void skipsEnrollmentsWithoutSessions() {
        memberDataSeeder.run(null);

        enrollmentSeeder.run(null);

        assertThat(enrollmentRepository.count()).isZero();
    }

    @Test
    void enrollsMembersAndUpdatesSpotsAndVisitsTogether() {
        memberDataSeeder.run(null);
        List<TrainingSession> sessions = List.of(
                session(TODAY.plusDays(1).atTime(8, 0), 20),
                session(TODAY.plusDays(1).atTime(18, 30), 12),
                session(TODAY.plusDays(2).atTime(19, 0), 2));
        int visitsBefore = cardRepository.findAll().stream().mapToInt(MembershipCard::getRemainingVisits).sum();

        enrollmentSeeder.run(null);
        enrollmentSeeder.run(null);
        entityManager.flush();

        List<Enrollment> enrollments = enrollmentRepository.findAll();
        assertThat(enrollments).hasSize(12);
        int visitsAfter = cardRepository.findAll().stream().mapToInt(MembershipCard::getRemainingVisits).sum();
        assertThat(visitsBefore - visitsAfter).isEqualTo(12);
        int spotsTaken = sessions.stream().mapToInt(session -> session.getCapacity() - session.getAvailableSpots()).sum();
        assertThat(spotsTaken).isEqualTo(12);
        assertThat(sessions.get(2).getAvailableSpots()).isEqualTo(2);
        Set<String> pairs = new HashSet<>();
        enrollments.forEach(e -> assertThat(pairs.add(e.getMember().getId() + "-" + e.getTrainingSession().getId())).isTrue());
    }

    private TrainingSession session(LocalDateTime startsAt, int capacity) {
        Gym gym = new Gym();
        gym.setName("Pulse " + startsAt);
        gym.setAddress("8 Kliment Ohridski Blvd");
        gym.setCity("Sofia");
        gym.setMaxCapacity(25);
        entityManager.persist(gym);
        WorkoutType yoga = new WorkoutType();
        yoga.setName("Yoga " + startsAt);
        yoga.setLevel(WorkoutLevel.BEGINNER);
        entityManager.persist(yoga);
        Trainer trainer = new Trainer();
        trainer.setFirstName("Elena");
        trainer.setLastName("Stoyanova");
        trainer.setEmail("elena." + startsAt.getDayOfMonth() + startsAt.getHour() + "@example.com");
        trainer.setWorkoutTypes(Set.of(yoga));
        entityManager.persist(trainer);

        TrainingSession session = new TrainingSession();
        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(yoga);
        session.setStartsAt(startsAt);
        session.setEndsAt(startsAt.plusHours(1));
        session.setCapacity(capacity);
        session.setAvailableSpots(capacity);
        return entityManager.persist(session);
    }

}
