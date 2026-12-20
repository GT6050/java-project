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

import com.tu.fitnessbooking.dto.GymRequest;
import com.tu.fitnessbooking.dto.GymResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.GymMapper;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

@ExtendWith(MockitoExtension.class)
class GymServiceTest {

    private static final GymRequest REQUEST = new GymRequest("Center", "1 Vitosha Blvd", "Sofia", 20);

    @Mock
    private GymRepository gymRepository;

    @Mock
    private TrainingSessionRepository sessionRepository;

    private GymService gymService;

    @BeforeEach
    void setUp() {
        gymService = new GymService(gymRepository, sessionRepository, Mappers.getMapper(GymMapper.class));
    }

    @Test
    void createSavesGym() {
        when(gymRepository.save(any(Gym.class))).thenAnswer(invocation -> {
            Gym gym = invocation.getArgument(0);
            gym.setId(1L);
            return gym;
        });

        GymResponse response = gymService.create(REQUEST);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.city()).isEqualTo("Sofia");
        assertThat(response.maxCapacity()).isEqualTo(20);
    }

    @Test
    void getThrowsWhenMissing() {
        when(gymRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> gymService.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateChangesFields() {
        Gym gym = gym(1L);
        when(gymRepository.findById(1L)).thenReturn(Optional.of(gym));
        when(gymRepository.saveAndFlush(gym)).thenReturn(gym);

        GymResponse response = gymService.update(1L, new GymRequest("North", "5 Main St", "Plovdiv", 30));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("North");
        assertThat(response.maxCapacity()).isEqualTo(30);
    }

    @Test
    void deleteRemovesGymWithoutSessions() {
        Gym gym = gym(1L);
        when(gymRepository.findById(1L)).thenReturn(Optional.of(gym));
        when(sessionRepository.existsByGymId(1L)).thenReturn(false);

        gymService.delete(1L);

        verify(gymRepository).delete(gym);
    }

    @Test
    void deleteRejectsGymWithSessions() {
        Gym gym = gym(1L);
        when(gymRepository.findById(1L)).thenReturn(Optional.of(gym));
        when(sessionRepository.existsByGymId(1L)).thenReturn(true);

        assertThatThrownBy(() -> gymService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(gymRepository, never()).delete(any());
    }

    private Gym gym(Long id) {
        Gym gym = new Gym();
        gym.setId(id);
        gym.setName("Center");
        gym.setAddress("1 Vitosha Blvd");
        gym.setCity("Sofia");
        gym.setMaxCapacity(20);
        return gym;
    }

}
