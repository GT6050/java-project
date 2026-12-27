package com.tu.fitnessbooking.seeder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.config.JpaAuditingConfig;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class SessionDataSeederTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-04T08:00:00Z"), ZoneId.of("Europe/Sofia"));

    @Autowired
    private GymRepository gymRepository;

    @Autowired
    private WorkoutTypeRepository workoutTypeRepository;

    @Autowired
    private TrainerRepository trainerRepository;

    @Autowired
    private TrainingSessionRepository sessionRepository;

    @Test
    void addsDataThatFollowsTheSessionRulesOnlyOnce() {
        SessionDataSeeder seeder = new SessionDataSeeder(gymRepository, workoutTypeRepository, trainerRepository,
                sessionRepository, CLOCK);

        seeder.run(null);
        seeder.run(null);

        assertThat(gymRepository.count()).isEqualTo(3);
        assertThat(workoutTypeRepository.count()).isEqualTo(5);
        assertThat(trainerRepository.count()).isEqualTo(4);
        List<TrainingSession> sessions = sessionRepository.findAll();
        assertThat(sessions).hasSize(43)
                .allMatch(session -> session.getStartsAt().isAfter(LocalDateTime.now(CLOCK)))
                .allMatch(session -> session.getCapacity() <= session.getGym().getMaxCapacity())
                .allMatch(session -> session.getTrainer().getWorkoutTypes().contains(session.getWorkoutType()));
        assertThat(sessions).filteredOn(session -> session.getCapacity() == 2).hasSize(1);
        assertThat(sessions).noneMatch(session -> sessions.stream().anyMatch(other -> other != session
                && other.getTrainer() == session.getTrainer()
                && other.getStartsAt().isBefore(session.getEndsAt())
                && other.getEndsAt().isAfter(session.getStartsAt())));
    }

}
