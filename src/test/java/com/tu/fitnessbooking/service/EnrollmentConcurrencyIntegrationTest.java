package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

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
 * Many requests at the same moment against the real locks. No @Transactional on the class,
 * so every call runs and commits in its own transaction like a real request.
 */
@SpringBootTest
@ActiveProfiles("test")
class EnrollmentConcurrencyIntegrationTest {

    private static final String PREFIX = "Concurrency";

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

    @Autowired
    private Clock clock;

    private final List<TrainingSession> sessions = new ArrayList<>();
    private final List<Member> members = new ArrayList<>();
    private final List<MembershipCard> cards = new ArrayList<>();
    private Gym gym;
    private WorkoutType workoutType;
    private Trainer trainer;
    private CardPlan cardPlan;

    @BeforeEach
    void setUp() {
        gym = new Gym();
        gym.setName(PREFIX + " Gym");
        gym.setAddress("1 Test Street");
        gym.setCity("Sofia");
        gym.setMaxCapacity(30);
        gym = gymRepository.save(gym);

        workoutType = new WorkoutType();
        workoutType.setName(PREFIX + " Spinning");
        workoutType.setLevel(WorkoutLevel.INTERMEDIATE);
        workoutType = workoutTypeRepository.save(workoutType);

        trainer = new Trainer();
        trainer.setFirstName("Test");
        trainer.setLastName("Trainer");
        trainer.setEmail("concurrency.trainer@example.com");
        trainer.setWorkoutTypes(Set.of(workoutType));
        trainer = trainerRepository.save(trainer);

        cardPlan = new CardPlan();
        cardPlan.setName(PREFIX + " Plan");
        cardPlan.setVisits(10);
        cardPlan.setValidityDays(60);
        cardPlan.setPrice(new BigDecimal("80.00"));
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
    void onlyOneOfTenMembersGetsTheLastSpot() throws Exception {
        TrainingSession session = session(1, 3);
        List<Member> tenMembers = membersWithCards(10, 5);

        Results results = runAtOnce(tenMembers.stream()
                .<Callable<EnrollmentResponse>>map(member -> () -> enroll(member, session))
                .toList());

        assertThat(results.successes()).isEqualTo(1);
        assertThat(results.conflicts()).isEqualTo(9);
        assertThat(results.otherErrors()).isEmpty();
        assertThat(sessionRepository.findById(session.getId()).orElseThrow().getAvailableSpots()).isZero();
        assertThat(enrolledIn(session)).isEqualTo(1);
    }

    @Test
    void exactlyFiveOfTwentyMembersGetFiveSpots() throws Exception {
        TrainingSession session = session(5, 4);
        List<Member> twentyMembers = membersWithCards(20, 5);

        Results results = runAtOnce(twentyMembers.stream()
                .<Callable<EnrollmentResponse>>map(member -> () -> enroll(member, session))
                .toList());

        assertThat(results.successes()).isEqualTo(5);
        assertThat(results.conflicts()).isEqualTo(15);
        assertThat(results.otherErrors()).isEmpty();
        assertThat(sessionRepository.findById(session.getId()).orElseThrow().getAvailableSpots()).isZero();
        assertThat(enrolledIn(session)).isEqualTo(5);
    }

    @Test
    void cardWithOneVisitIsUsedOnlyOnceAcrossFiveSessions() throws Exception {
        Member member = membersWithCards(1, 1).getFirst();
        // Different days, so the daily limit of 2 is not what stops the other requests
        List<TrainingSession> fiveSessions = new ArrayList<>();
        for (int day = 3; day < 8; day++) {
            fiveSessions.add(session(10, day));
        }

        Results results = runAtOnce(fiveSessions.stream()
                .<Callable<EnrollmentResponse>>map(session -> () -> enroll(member, session))
                .toList());

        assertThat(results.successes()).isEqualTo(1);
        assertThat(results.conflicts()).isEqualTo(4);
        assertThat(results.otherErrors()).isEmpty();
        MembershipCard card = cardRepository.findById(cards.getFirst().getId()).orElseThrow();
        assertThat(card.getRemainingVisits()).isZero();
        assertThat(card.getStatus()).isEqualTo(CardStatus.USED_UP);
    }

    @Test
    void cancellingTheSameEnrollmentAtOnceGivesTheSpotAndVisitBackOnce() throws Exception {
        TrainingSession session = session(3, 5);
        Member member = membersWithCards(1, 5).getFirst();
        Long enrollmentId = enroll(member, session).id();

        List<Callable<EnrollmentResponse>> cancels = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            cancels.add(() -> enrollmentService.cancel(enrollmentId));
        }
        Results results = runAtOnce(cancels);

        assertThat(results.successes()).isEqualTo(1);
        assertThat(results.conflicts()).isEqualTo(4);
        assertThat(results.otherErrors()).isEmpty();
        assertThat(sessionRepository.findById(session.getId()).orElseThrow().getAvailableSpots()).isEqualTo(3);
        assertThat(cardRepository.findById(cards.getFirst().getId()).orElseThrow().getRemainingVisits())
                .isEqualTo(5);
    }

    private EnrollmentResponse enroll(Member member, TrainingSession session) {
        return enrollmentService.enroll(new EnrollmentRequest(member.getId(), session.getId()));
    }

    // All tasks wait on one latch, so they reach the service at the same moment
    private Results runAtOnce(List<Callable<EnrollmentResponse>> tasks) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<EnrollmentResponse>> futures = new ArrayList<>();
            for (Callable<EnrollmentResponse> task : tasks) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            int successes = 0;
            int conflicts = 0;
            List<Throwable> otherErrors = new ArrayList<>();
            for (Future<EnrollmentResponse> future : futures) {
                try {
                    future.get(60, TimeUnit.SECONDS);
                    successes++;
                } catch (ExecutionException ex) {
                    if (ex.getCause() instanceof ConflictException) {
                        conflicts++;
                    } else {
                        otherErrors.add(ex.getCause());
                    }
                }
            }
            return new Results(successes, conflicts, otherErrors);
        } finally {
            executor.shutdownNow();
        }
    }

    private long enrolledIn(TrainingSession session) {
        return enrollmentRepository.findAll().stream()
                .filter(enrollment -> enrollment.getTrainingSession().getId().equals(session.getId()))
                .filter(enrollment -> enrollment.getStatus() == EnrollmentStatus.ENROLLED)
                .count();
    }

    private TrainingSession session(int capacity, int daysAhead) {
        LocalDateTime startsAt = LocalDate.now(clock).plusDays(daysAhead).atTime(10, 0);
        TrainingSession session = new TrainingSession();
        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(workoutType);
        session.setStartsAt(startsAt);
        session.setEndsAt(startsAt.plusHours(1));
        session.setCapacity(capacity);
        session.setAvailableSpots(capacity);
        session = sessionRepository.save(session);
        sessions.add(session);
        return session;
    }

    private List<Member> membersWithCards(int count, int visits) {
        LocalDate today = LocalDate.now(clock);
        List<Member> created = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Member member = new Member();
            member.setFirstName("Member");
            member.setLastName("Number" + (members.size() + 1));
            member.setEmail("concurrency.member" + (members.size() + 1) + "@example.com");
            member = memberRepository.save(member);
            members.add(member);
            created.add(member);

            MembershipCard card = new MembershipCard();
            card.setMember(member);
            card.setCardPlan(cardPlan);
            card.setRemainingVisits(visits);
            card.setValidFrom(today);
            card.setValidUntil(today.plusDays(cardPlan.getValidityDays()));
            card.setPricePaid(cardPlan.getPrice());
            cards.add(cardRepository.save(card));
        }
        return created;
    }

    private record Results(int successes, int conflicts, List<Throwable> otherErrors) {

    }

}
