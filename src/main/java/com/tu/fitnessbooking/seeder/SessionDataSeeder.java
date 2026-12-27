package com.tu.fitnessbooking.seeder;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Profile("dev")
@Order(10)
@RequiredArgsConstructor
@Slf4j
public class SessionDataSeeder implements ApplicationRunner {

    private static final int DAYS = 14;

    private final GymRepository gymRepository;
    private final WorkoutTypeRepository workoutTypeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingSessionRepository sessionRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (gymRepository.count() > 0 || workoutTypeRepository.count() > 0 || trainerRepository.count() > 0) {
            log.info("Gyms, workout types and trainers already exist, skipping demo data");
            return;
        }

        Gym center = gym("Pulse Center", "8 Kliment Ohridski Blvd", "Sofia", 25);
        Gym studio = gym("Pulse Studio", "42 Vitosha Blvd", "Sofia", 12);
        Gym plovdiv = gym("Pulse Plovdiv", "15 Ivan Vazov St", "Plovdiv", 20);

        WorkoutType yoga = workoutType("Yoga", "Stretching, balance and breathing", WorkoutLevel.BEGINNER);
        WorkoutType pilates = workoutType("Pilates", "Core strength and posture", WorkoutLevel.BEGINNER);
        WorkoutType spinning = workoutType("Spinning", "Indoor cycling in intervals", WorkoutLevel.INTERMEDIATE);
        WorkoutType functional = workoutType("Functional Training", "Full body circuit with free weights",
                WorkoutLevel.INTERMEDIATE);
        WorkoutType crossfit = workoutType("CrossFit", "High intensity strength and conditioning",
                WorkoutLevel.ADVANCED);

        Trainer elena = trainer("Elena", "Stoyanova", "Yoga and pilates instructor", yoga, pilates);
        Trainer nikolay = trainer("Nikolay", "Angelov", "Strength and conditioning coach", crossfit, functional);
        Trainer desislava = trainer("Desislava", "Ilieva", "Indoor cycling instructor", spinning, functional);
        Trainer martin = trainer("Martin", "Kolev", "Coach at the Plovdiv gym", yoga, crossfit);

        LocalDate today = LocalDate.now(clock);
        List<TrainingSession> sessions = new ArrayList<>();
        for (int i = 1; i <= DAYS; i++) {
            LocalDate day = today.plusDays(i);
            if (i % 2 == 1) {
                sessions.add(session(center, elena, yoga, day.atTime(8, 0), 60, 20));
                sessions.add(session(center, nikolay, crossfit, day.atTime(18, 30), 60, 12));
                sessions.add(session(plovdiv, martin, yoga, day.atTime(19, 0), 75, 15));
            } else {
                sessions.add(session(studio, elena, pilates, day.atTime(9, 0), 60, 10));
                sessions.add(session(center, desislava, spinning, day.atTime(18, 0), 45, 15));
                sessions.add(session(plovdiv, martin, crossfit, day.atTime(19, 0), 60, 12));
            }
        }
        // Two spots only, to show what happens when a session fills up
        sessions.add(session(studio, nikolay, functional, today.plusDays(3).atTime(20, 0), 60, 2));
        sessionRepository.saveAll(sessions);

        log.info("Added {} gyms, {} workout types, {} trainers and {} training sessions", gymRepository.count(),
                workoutTypeRepository.count(), trainerRepository.count(), sessions.size());
    }

    private Gym gym(String name, String address, String city, int maxCapacity) {
        Gym gym = new Gym();
        gym.setName(name);
        gym.setAddress(address);
        gym.setCity(city);
        gym.setMaxCapacity(maxCapacity);
        return gymRepository.save(gym);
    }

    private WorkoutType workoutType(String name, String description, WorkoutLevel level) {
        WorkoutType workoutType = new WorkoutType();
        workoutType.setName(name);
        workoutType.setDescription(description);
        workoutType.setLevel(level);
        return workoutTypeRepository.save(workoutType);
    }

    private Trainer trainer(String firstName, String lastName, String bio, WorkoutType... workoutTypes) {
        Trainer trainer = new Trainer();
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        trainer.setEmail((firstName + "." + lastName + "@example.com").toLowerCase());
        trainer.setBio(bio);
        trainer.setWorkoutTypes(Set.of(workoutTypes));
        return trainerRepository.save(trainer);
    }

    private TrainingSession session(Gym gym, Trainer trainer, WorkoutType workoutType, LocalDateTime startsAt,
            int minutes, int capacity) {
        TrainingSession session = new TrainingSession();
        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(workoutType);
        session.setStartsAt(startsAt);
        session.setEndsAt(startsAt.plusMinutes(minutes));
        session.setCapacity(capacity);
        session.setAvailableSpots(capacity);
        return session;
    }

}
