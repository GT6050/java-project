package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.fitnessbooking.dto.WorkoutTypeRequest;
import com.tu.fitnessbooking.dto.WorkoutTypeResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.WorkoutTypeMapper;
import com.tu.fitnessbooking.model.WorkoutLevel;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

@ExtendWith(MockitoExtension.class)
class WorkoutTypeServiceTest {

    private static final WorkoutTypeRequest REQUEST =
            new WorkoutTypeRequest("Yoga", "Slow stretching", WorkoutLevel.BEGINNER);

    @Mock
    private WorkoutTypeRepository workoutTypeRepository;

    @Mock
    private TrainerRepository trainerRepository;

    @Mock
    private TrainingSessionRepository sessionRepository;

    private WorkoutTypeService workoutTypeService;

    @BeforeEach
    void setUp() {
        workoutTypeService = new WorkoutTypeService(workoutTypeRepository, trainerRepository, sessionRepository,
                Mappers.getMapper(WorkoutTypeMapper.class));
    }

    @Test
    void createSavesWorkoutType() {
        when(workoutTypeRepository.existsByName("Yoga")).thenReturn(false);
        when(workoutTypeRepository.save(any(WorkoutType.class))).thenAnswer(invocation -> {
            WorkoutType workoutType = invocation.getArgument(0);
            workoutType.setId(1L);
            return workoutType;
        });

        WorkoutTypeResponse response = workoutTypeService.create(REQUEST);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.level()).isEqualTo(WorkoutLevel.BEGINNER);
    }

    @Test
    void createRejectsDuplicateName() {
        when(workoutTypeRepository.existsByName("Yoga")).thenReturn(true);

        assertThatThrownBy(() -> workoutTypeService.create(REQUEST)).isInstanceOf(ConflictException.class);
        verify(workoutTypeRepository, never()).save(any());
    }

    @Test
    void getThrowsWhenMissing() {
        when(workoutTypeRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workoutTypeService.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateRejectsNameOfAnotherWorkoutType() {
        when(workoutTypeRepository.findById(1L)).thenReturn(Optional.of(workoutType(1L)));
        when(workoutTypeRepository.existsByNameAndIdNot("Yoga", 1L)).thenReturn(true);

        assertThatThrownBy(() -> workoutTypeService.update(1L, REQUEST)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateChangesFields() {
        WorkoutType workoutType = workoutType(1L);
        when(workoutTypeRepository.findById(1L)).thenReturn(Optional.of(workoutType));
        when(workoutTypeRepository.existsByNameAndIdNot("Yoga", 1L)).thenReturn(false);
        when(workoutTypeRepository.saveAndFlush(workoutType)).thenReturn(workoutType);

        WorkoutTypeResponse response = workoutTypeService.update(1L, REQUEST);

        assertThat(response.name()).isEqualTo("Yoga");
        assertThat(response.description()).isEqualTo("Slow stretching");
    }

    @Test
    void deleteRejectsWorkoutTypeOfTrainer() {
        when(workoutTypeRepository.findById(1L)).thenReturn(Optional.of(workoutType(1L)));
        when(trainerRepository.existsByWorkoutTypesId(1L)).thenReturn(true);

        assertThatThrownBy(() -> workoutTypeService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(workoutTypeRepository, never()).delete(any());
    }

    @Test
    void deleteRejectsWorkoutTypeWithSessions() {
        when(workoutTypeRepository.findById(1L)).thenReturn(Optional.of(workoutType(1L)));
        when(sessionRepository.existsByWorkoutTypeId(1L)).thenReturn(true);

        assertThatThrownBy(() -> workoutTypeService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(workoutTypeRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesUnusedWorkoutType() {
        WorkoutType workoutType = workoutType(1L);
        when(workoutTypeRepository.findById(1L)).thenReturn(Optional.of(workoutType));

        workoutTypeService.delete(1L);

        verify(workoutTypeRepository).delete(workoutType);
    }

    private WorkoutType workoutType(Long id) {
        WorkoutType workoutType = new WorkoutType();
        workoutType.setId(id);
        workoutType.setName("Pilates");
        workoutType.setLevel(WorkoutLevel.INTERMEDIATE);
        return workoutType;
    }

}
