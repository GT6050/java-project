package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.dto.EnrollmentRequest;
import com.tu.fitnessbooking.dto.SessionResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.CardStatus;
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
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

// No @Transactional here, so the service calls commit like real requests
@SpringBootTest
@ActiveProfiles("test")
class SessionCancellationIntegrationTest {

    @Autowired
    private SessionService sessionService;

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

    private CardPlan cardPlan;
    private Long sessionId;

    @BeforeEach
    void setUp() {
        Gym gym = new Gym();
        gym.setName("Center");
        gym.setAddress("1 Vitosha Blvd");
        gym.setCity("Sofia");
        gym.setMaxCapacity(20);
        gymRepository.save(gym);

        WorkoutType yoga = new WorkoutType();
        yoga.setName("Yoga");
        yoga.setLevel(WorkoutLevel.BEGINNER);
        workoutTypeRepository.save(yoga);

        Trainer trainer = new Trainer();
        trainer.setFirstName("Ivan");
        trainer.setLastName("Petrov");
        trainer.setEmail("ivan.petrov@example.com");
        trainer.setWorkoutTypes(Set.of(yoga));
        trainerRepository.save(trainer);

        cardPlan = new CardPlan();
        cardPlan.setName("Standard 8");
        cardPlan.setVisits(8);
        cardPlan.setValidityDays(30);
        cardPlan.setPrice(new BigDecimal("64.00"));
        cardPlanRepository.save(cardPlan);

        LocalDateTime startsAt = LocalDate.now(clock).plusDays(3).atTime(18, 0);
        TrainingSession session = new TrainingSession();
        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(yoga);
        session.setStartsAt(startsAt);
        session.setEndsAt(startsAt.plusHours(1));
        session.setCapacity(5);
        session.setAvailableSpots(5);
        sessionId = sessionRepository.save(session).getId();
    }

    @AfterEach
    void cleanUp() {
        enrollmentRepository.deleteAll();
        cardRepository.deleteAll();
        memberRepository.deleteAll();
        cardPlanRepository.deleteAll();
        sessionRepository.deleteAll();
        trainerRepository.deleteAll();
        workoutTypeRepository.deleteAll();
        gymRepository.deleteAll();
    }

    @Test
    void cancelsEnrollmentsAndGivesVisitsBack() {
        Long maria = enrolledCard("maria", 8);
        Long stefan = enrolledCard("stefan", 5);
        Long yana = enrolledCard("yana", 1);
        assertCard(maria, 7, CardStatus.ACTIVE);
        assertCard(stefan, 4, CardStatus.ACTIVE);
        assertCard(yana, 0, CardStatus.USED_UP);
        assertThat(sessionService.get(sessionId).availableSpots()).isEqualTo(2);

        SessionResponse response = sessionService.cancel(sessionId);

        assertThat(response.status()).isEqualTo(SessionStatus.CANCELLED);
        SessionResponse saved = sessionService.get(sessionId);
        assertThat(saved.status()).isEqualTo(SessionStatus.CANCELLED);
        assertThat(saved.availableSpots()).isEqualTo(5);
        List<Enrollment> enrollments = enrollmentRepository.findAll();
        assertThat(enrollments).hasSize(3).allSatisfy(enrollment -> {
            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);
            assertThat(enrollment.getCancelledAt()).isNotNull();
        });
        assertCard(maria, 8, CardStatus.ACTIVE);
        assertCard(stefan, 5, CardStatus.ACTIVE);
        assertCard(yana, 1, CardStatus.ACTIVE);
    }

    @Test
    void secondCancelIsRejectedAndGivesNothingBack() {
        Long card = enrolledCard("maria", 8);
        sessionService.cancel(sessionId);

        assertThatThrownBy(() -> sessionService.cancel(sessionId)).isInstanceOf(ConflictException.class);

        assertCard(card, 8, CardStatus.ACTIVE);
        assertThat(sessionService.get(sessionId).availableSpots()).isEqualTo(5);
    }

    private Long enrolledCard(String name, int visits) {
        Member member = new Member();
        member.setFirstName("Member");
        member.setLastName(name);
        member.setEmail(name + "@example.com");
        memberRepository.save(member);

        LocalDate today = LocalDate.now(clock);
        MembershipCard card = new MembershipCard();
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(visits);
        card.setValidFrom(today);
        card.setValidUntil(today.plusDays(30));
        card.setPricePaid(cardPlan.getPrice());
        cardRepository.save(card);

        enrollmentService.enroll(new EnrollmentRequest(member.getId(), sessionId));
        return card.getId();
    }

    private void assertCard(Long id, int remainingVisits, CardStatus status) {
        MembershipCard card = cardRepository.findById(id).orElseThrow();
        assertThat(card.getRemainingVisits()).isEqualTo(remainingVisits);
        assertThat(card.getStatus()).isEqualTo(status);
    }

}
