package com.tu.fitnessbooking.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.config.JpaAuditingConfig;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class EnrollmentRepositoryTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    private TrainingSession session;
    private Member member;
    private MembershipCard card;

    @BeforeEach
    void setUp() {
        Gym gym = new Gym();
        gym.setName("Center");
        gym.setAddress("1 Vitosha Blvd");
        gym.setCity("Sofia");
        gym.setMaxCapacity(20);
        entityManager.persist(gym);

        WorkoutType yoga = new WorkoutType();
        yoga.setName("Yoga");
        yoga.setLevel(WorkoutLevel.BEGINNER);
        entityManager.persist(yoga);

        Trainer trainer = new Trainer();
        trainer.setFirstName("Elena");
        trainer.setLastName("Stoyanova");
        trainer.setEmail("elena.stoyanova@example.com");
        trainer.setWorkoutTypes(Set.of(yoga));
        entityManager.persist(trainer);

        session = new TrainingSession();
        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(yoga);
        session.setStartsAt(START);
        session.setEndsAt(START.plusHours(1));
        session.setCapacity(10);
        session.setAvailableSpots(10);
        entityManager.persist(session);

        member = new Member();
        member.setFirstName("Ivan");
        member.setLastName("Petrov");
        member.setEmail("ivan.petrov@example.com");
        entityManager.persist(member);

        CardPlan cardPlan = new CardPlan();
        cardPlan.setName("Standard 8");
        cardPlan.setVisits(8);
        cardPlan.setValidityDays(30);
        cardPlan.setPrice(new BigDecimal("64.00"));
        entityManager.persist(cardPlan);

        card = new MembershipCard();
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(8);
        card.setValidFrom(LocalDate.of(2027, 1, 1));
        card.setValidUntil(LocalDate.of(2027, 1, 31));
        card.setPricePaid(new BigDecimal("64.00"));
        entityManager.persist(card);
    }

    @Test
    void savesEnrolledEnrollmentWithRelations() {
        Enrollment saved = enrollmentRepository.saveAndFlush(enrollment());
        entityManager.clear();

        Enrollment found = enrollmentRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(found.getCancelledAt()).isNull();
        assertThat(found.getMember().getEmail()).isEqualTo("ivan.petrov@example.com");
        assertThat(found.getTrainingSession().getStartsAt()).isEqualTo(START);
        assertThat(found.getMembershipCard().getRemainingVisits()).isEqualTo(8);
    }

    @Test
    void rejectsSecondEnrollmentOfSameMemberForSameSession() {
        enrollmentRepository.saveAndFlush(enrollment());
        Enrollment duplicate = enrollment();
        duplicate.setStatus(EnrollmentStatus.CANCELLED);

        assertThatThrownBy(() -> enrollmentRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void listsForSessionWithDetailsLoaded() {
        enrollmentRepository.saveAndFlush(enrollment());
        entityManager.clear();

        Page<Enrollment> page = enrollmentRepository.findByTrainingSessionId(session.getId(), PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(1);
        Enrollment found = page.getContent().getFirst();
        assertThat(Hibernate.isInitialized(found.getMember())).isTrue();
        assertThat(Hibernate.isInitialized(found.getTrainingSession().getGym())).isTrue();
        assertThat(Hibernate.isInitialized(found.getTrainingSession().getWorkoutType())).isTrue();
        assertThat(Hibernate.isInitialized(found.getMembershipCard().getCardPlan())).isTrue();
    }

    @Test
    void listsForMemberAndFindsWithDetails() {
        Enrollment saved = enrollmentRepository.saveAndFlush(enrollment());
        entityManager.clear();

        assertThat(enrollmentRepository.findByMemberId(member.getId(), PageRequest.of(0, 10)).getContent())
                .extracting(Enrollment::getId).containsExactly(saved.getId());
        assertThat(enrollmentRepository.findByMemberId(member.getId() + 100, PageRequest.of(0, 10))).isEmpty();
        Enrollment found = enrollmentRepository.findWithDetailsById(saved.getId()).orElseThrow();
        assertThat(Hibernate.isInitialized(found.getTrainingSession().getGym())).isTrue();
    }

    @Test
    void findsLockKeysWithoutLoadingTheEnrollment() {
        Enrollment saved = enrollmentRepository.saveAndFlush(enrollment());
        entityManager.clear();

        EnrollmentRepository.LockKeys keys = enrollmentRepository.findLockKeys(saved.getId()).orElseThrow();

        assertThat(keys.getSessionId()).isEqualTo(session.getId());
        assertThat(keys.getCardId()).isEqualTo(card.getId());
        assertThat(enrollmentRepository.findLockKeys(saved.getId() + 100)).isEmpty();
        assertThat(enrollmentRepository.findByIdForUpdate(saved.getId())).isPresent();
    }

    @Test
    void findsCardsAndEnrollmentsOfActiveEnrollmentsInSession() {
        Enrollment active = enrollmentRepository.saveAndFlush(enrollment());
        Member other = new Member();
        other.setFirstName("Maria");
        other.setLastName("Ivanova");
        other.setEmail("maria.ivanova@example.com");
        entityManager.persist(other);
        Enrollment cancelled = enrollment();
        cancelled.setMember(other);
        cancelled.setStatus(EnrollmentStatus.CANCELLED);
        enrollmentRepository.saveAndFlush(cancelled);
        entityManager.clear();

        assertThat(enrollmentRepository.findCardIds(session.getId(), EnrollmentStatus.ENROLLED))
                .containsExactly(card.getId());
        assertThat(enrollmentRepository.findByTrainingSessionIdAndStatus(session.getId(), EnrollmentStatus.ENROLLED))
                .extracting(Enrollment::getId).containsExactly(active.getId());
        assertThat(enrollmentRepository.findByMemberIdAndTrainingSessionId(other.getId(), session.getId()))
                .get().extracting(Enrollment::getStatus).isEqualTo(EnrollmentStatus.CANCELLED);
    }

    @Test
    void countsActiveEnrollmentsOfMemberOnOneDay() {
        enrollmentRepository.saveAndFlush(enrollment());
        List<EnrollmentStatus> counted = List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.ATTENDED);
        LocalDateTime day = START.toLocalDate().atStartOfDay();

        assertThat(enrollmentRepository.countForMemberOnDay(member.getId(), counted, day, day.plusDays(1)))
                .isEqualTo(1);
        assertThat(enrollmentRepository.countForMemberOnDay(member.getId(), counted, day.plusDays(1),
                day.plusDays(2))).isZero();
        assertThat(enrollmentRepository.countForMemberOnDay(member.getId(), List.of(EnrollmentStatus.CANCELLED),
                day, day.plusDays(1))).isZero();
    }

    @Test
    void findsScheduledSessionsThatHaveEnded() {
        assertThat(enrollmentRepository.findEndedScheduledSessionIds(START.plusMinutes(59))).isEmpty();
        assertThat(enrollmentRepository.findEndedScheduledSessionIds(START.plusHours(1)))
                .containsExactly(session.getId());

        session.setStatus(SessionStatus.CANCELLED);
        entityManager.flush();
        assertThat(enrollmentRepository.findEndedScheduledSessionIds(START.plusDays(1))).isEmpty();
    }

    private Enrollment enrollment() {
        Enrollment enrollment = new Enrollment();
        enrollment.setMember(member);
        enrollment.setTrainingSession(session);
        enrollment.setMembershipCard(card);
        return enrollment;
    }

}
