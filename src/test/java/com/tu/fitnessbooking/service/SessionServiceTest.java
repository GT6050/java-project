package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.tu.fitnessbooking.dto.SessionRequest;
import com.tu.fitnessbooking.dto.SessionResponse;
import com.tu.fitnessbooking.exception.BadRequestException;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.SessionMapper;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);
    private static final SessionRequest REQUEST = request(10);

    @Mock
    private TrainingSessionRepository sessionRepository;

    @Mock
    private GymRepository gymRepository;

    @Mock
    private TrainerRepository trainerRepository;

    @Mock
    private WorkoutTypeRepository workoutTypeRepository;

    @Mock
    private EnrollmentService enrollmentService;

    private Gym gym;
    private Trainer trainer;
    private WorkoutType yoga;
    private SessionService sessionService;

    @BeforeEach
    void setUp() {
        gym = new Gym();
        gym.setId(1L);
        gym.setName("Center");
        gym.setMaxCapacity(20);
        yoga = new WorkoutType();
        yoga.setId(3L);
        yoga.setName("Yoga");
        trainer = new Trainer();
        trainer.setId(2L);
        trainer.setFirstName("Ivan");
        trainer.setLastName("Petrov");
        trainer.setWorkoutTypes(Set.of(yoga));

        lenient().when(gymRepository.findById(1L)).thenReturn(Optional.of(gym));
        lenient().when(trainerRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(trainer));
        lenient().when(workoutTypeRepository.findById(3L)).thenReturn(Optional.of(yoga));

        sessionService = new SessionService(sessionRepository, gymRepository, trainerRepository,
                workoutTypeRepository, Mappers.getMapper(SessionMapper.class), enrollmentService);
    }

    @Test
    void searchIncludesTheLastDayAndIgnoresBlankCity() {
        LocalDate day = START.toLocalDate();
        Pageable pageable = Pageable.ofSize(10);
        when(sessionRepository.search(null, null, null, day.atStartOfDay(), day.plusDays(1).atStartOfDay(), true,
                pageable)).thenReturn(Page.empty());

        assertThat(sessionService.search(" ", null, null, day, day, true, pageable)).isEmpty();
    }

    @Test
    void searchRejectsReversedPeriod() {
        LocalDate day = START.toLocalDate();

        assertThatThrownBy(() -> sessionService.search(null, null, null, day, day.minusDays(1), false,
                Pageable.ofSize(10))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void createStartsScheduledWithAllSpotsFree() {
        when(sessionRepository.save(any(TrainingSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SessionResponse response = sessionService.create(REQUEST);

        assertThat(response.status()).isEqualTo(SessionStatus.SCHEDULED);
        assertThat(response.capacity()).isEqualTo(10);
        assertThat(response.availableSpots()).isEqualTo(10);
        assertThat(response.gymName()).isEqualTo("Center");
        assertThat(response.trainerName()).isEqualTo("Ivan Petrov");
        assertThat(response.workoutTypeName()).isEqualTo("Yoga");
    }

    @Test
    void createRejectsUnknownGym() {
        when(gymRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.create(REQUEST))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Gym 1 not found");
        verify(sessionRepository, never()).save(any());
    }

    @Test
    void getThrowsWhenMissing() {
        when(sessionRepository.findWithDetailsById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createRejectsCapacityOverGymLimit() {
        assertCreateConflict(request(21), "Capacity is over the gym limit of 20");
    }

    @Test
    void createRejectsTrainerWhoCannotLeadTheWorkoutType() {
        trainer.setWorkoutTypes(Set.of());

        assertCreateConflict(REQUEST, "Trainer 2 cannot lead Yoga");
    }

    @Test
    void createRejectsOverlappingSessionOfTheTrainer() {
        when(sessionRepository.existsOverlapping(2L, START, START.plusHours(1), null)).thenReturn(true);

        assertCreateConflict(REQUEST, "Trainer 2 has another session at this time");
    }

    @Test
    void updateKeepsTakenSpotsWhenCapacityChanges() {
        TrainingSession session = existingSession(10, 6);
        when(sessionRepository.saveAndFlush(session)).thenReturn(session);

        SessionResponse response = sessionService.update(5L, request(15));

        assertThat(response.capacity()).isEqualTo(15);
        assertThat(response.availableSpots()).isEqualTo(11);
        verify(sessionRepository).existsOverlapping(2L, START, START.plusHours(1), 5L);
    }

    @Test
    void updateAllowsCapacityEqualToTakenSpots() {
        TrainingSession session = existingSession(10, 6);
        when(sessionRepository.saveAndFlush(session)).thenReturn(session);

        assertThat(sessionService.update(5L, request(4)).availableSpots()).isZero();
    }

    @Test
    void updateRejectsCapacityBelowTakenSpots() {
        existingSession(10, 6);

        assertThatThrownBy(() -> sessionService.update(5L, request(3)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Capacity is below the 4 taken spots");
    }

    @Test
    void updateRejectsOverlapAfterMovingTheSession() {
        existingSession(10, 10);
        when(sessionRepository.existsOverlapping(2L, START, START.plusHours(1), 5L)).thenReturn(true);

        assertThatThrownBy(() -> sessionService.update(5L, REQUEST)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateRejectsCancelledSession() {
        existingSession(10, 10).setStatus(SessionStatus.CANCELLED);

        assertThatThrownBy(() -> sessionService.update(5L, REQUEST)).isInstanceOf(ConflictException.class);
    }

    @Test
    void deleteRejectsSessionWithTakenSpots() {
        existingSession(10, 9);

        assertThatThrownBy(() -> sessionService.delete(5L)).isInstanceOf(ConflictException.class);
        verify(sessionRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesSessionWithoutEnrollments() {
        TrainingSession session = existingSession(10, 10);

        sessionService.delete(5L);

        verify(sessionRepository).delete(session);
    }

    private void assertCreateConflict(SessionRequest request, String message) {
        assertThatThrownBy(() -> sessionService.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage(message);
        verify(sessionRepository, never()).save(any());
    }

    private TrainingSession existingSession(int capacity, int availableSpots) {
        TrainingSession session = new TrainingSession();
        session.setId(5L);
        session.setCapacity(capacity);
        session.setAvailableSpots(availableSpots);
        when(sessionRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(session));
        return session;
    }

    private static SessionRequest request(int capacity) {
        return new SessionRequest(1L, 2L, 3L, START, START.plusHours(1), capacity);
    }

}
