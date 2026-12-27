package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.fitnessbooking.dto.TrainerRequest;
import com.tu.fitnessbooking.dto.TrainerResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.TrainerMapper;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    private static final TrainerRequest REQUEST =
            new TrainerRequest("Ivan", "Petrov", "ivan@example.com", "Yoga coach", Set.of(1L, 2L));
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-04T08:00:00Z"), ZoneOffset.UTC);

    @Mock
    private TrainerRepository trainerRepository;

    @Mock
    private WorkoutTypeRepository workoutTypeRepository;

    @Mock
    private TrainingSessionRepository sessionRepository;

    private TrainerService trainerService;

    @BeforeEach
    void setUp() {
        trainerService = new TrainerService(trainerRepository, workoutTypeRepository, sessionRepository,
                Mappers.getMapper(TrainerMapper.class), CLOCK);
    }

    @Test
    void createLinksWorkoutTypes() {
        when(trainerRepository.existsByEmail("ivan@example.com")).thenReturn(false);
        when(workoutTypeRepository.findAllById(REQUEST.workoutTypeIds()))
                .thenReturn(List.of(workoutType(1L, "Yoga"), workoutType(2L, "Pilates")));
        when(trainerRepository.save(any(Trainer.class))).thenAnswer(invocation -> {
            Trainer trainer = invocation.getArgument(0);
            trainer.setId(1L);
            return trainer;
        });

        TrainerResponse response = trainerService.create(REQUEST);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.workoutTypes()).containsExactly("Pilates", "Yoga");
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(trainerRepository.existsByEmail("ivan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> trainerService.create(REQUEST)).isInstanceOf(ConflictException.class);
        verify(trainerRepository, never()).save(any());
    }

    @Test
    void createRejectsUnknownWorkoutType() {
        when(trainerRepository.existsByEmail("ivan@example.com")).thenReturn(false);
        when(workoutTypeRepository.findAllById(REQUEST.workoutTypeIds()))
                .thenReturn(List.of(workoutType(1L, "Yoga")));

        assertThatThrownBy(() -> trainerService.create(REQUEST))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("[2]");
        verify(trainerRepository, never()).save(any());
    }

    @Test
    void updateReplacesWorkoutTypes() {
        Trainer trainer = trainer(1L);
        trainer.setWorkoutTypes(Set.of(workoutType(3L, "Crossfit")));
        when(trainerRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(trainer));
        when(trainerRepository.existsByEmailAndIdNot("ivan@example.com", 1L)).thenReturn(false);
        when(workoutTypeRepository.findAllById(REQUEST.workoutTypeIds()))
                .thenReturn(List.of(workoutType(1L, "Yoga"), workoutType(2L, "Pilates")));
        when(trainerRepository.saveAndFlush(trainer)).thenReturn(trainer);

        TrainerResponse response = trainerService.update(1L, REQUEST);

        assertThat(response.bio()).isEqualTo("Yoga coach");
        assertThat(response.workoutTypes()).containsExactly("Pilates", "Yoga");
    }

    @Test
    void updateRejectsRemovedWorkoutTypeWithUpcomingSessions() {
        when(trainerRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(trainer(1L)));
        when(sessionRepository.existsByTrainerIdAndWorkoutTypeIdNotInAndStatusAndStartsAtAfter(1L,
                REQUEST.workoutTypeIds(), SessionStatus.SCHEDULED, LocalDateTime.now(CLOCK))).thenReturn(true);

        assertThatThrownBy(() -> trainerService.update(1L, REQUEST)).isInstanceOf(ConflictException.class);
        verify(trainerRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateRejectsEmailOfAnotherTrainer() {
        when(trainerRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(trainer(1L)));
        when(trainerRepository.existsByEmailAndIdNot("ivan@example.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> trainerService.update(1L, REQUEST)).isInstanceOf(ConflictException.class);
    }

    @Test
    void getThrowsWhenMissing() {
        when(trainerRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> trainerService.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRejectsTrainerWithSessions() {
        when(trainerRepository.findById(1L)).thenReturn(Optional.of(trainer(1L)));
        when(sessionRepository.existsByTrainerId(1L)).thenReturn(true);

        assertThatThrownBy(() -> trainerService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(trainerRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesTrainerWithoutSessions() {
        Trainer trainer = trainer(1L);
        when(trainerRepository.findById(1L)).thenReturn(Optional.of(trainer));

        trainerService.delete(1L);

        verify(trainerRepository).delete(trainer);
    }

    private Trainer trainer(Long id) {
        Trainer trainer = new Trainer();
        trainer.setId(id);
        trainer.setFirstName("Ivan");
        trainer.setLastName("Petrov");
        trainer.setEmail("ivan.old@example.com");
        return trainer;
    }

    private WorkoutType workoutType(Long id, String name) {
        WorkoutType workoutType = new WorkoutType();
        workoutType.setId(id);
        workoutType.setName(name);
        workoutType.setLevel(WorkoutLevel.BEGINNER);
        return workoutType;
    }

}
