package com.tu.fitnessbooking.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.config.JpaAuditingConfig;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;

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
