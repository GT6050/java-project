package com.tu.fitnessbooking.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.SessionRequest;
import com.tu.fitnessbooking.dto.SessionResponse;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.SessionMapper;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final TrainingSessionRepository sessionRepository;
    private final GymRepository gymRepository;
    private final TrainerRepository trainerRepository;
    private final WorkoutTypeRepository workoutTypeRepository;
    private final SessionMapper sessionMapper;

    @Transactional
    public SessionResponse create(SessionRequest request) {
        TrainingSession session = new TrainingSession();
        session.setGym(findGym(request.gymId()));
        session.setTrainer(findTrainer(request.trainerId()));
        session.setWorkoutType(findWorkoutType(request.workoutTypeId()));
        session.setStartsAt(request.startsAt());
        session.setEndsAt(request.endsAt());
        session.setCapacity(request.capacity());
        session.setAvailableSpots(request.capacity());
        return sessionMapper.toResponse(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public SessionResponse get(Long id) {
        return sessionRepository.findWithDetailsById(id)
                .map(sessionMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Training session " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public Page<SessionResponse> list(Pageable pageable) {
        return sessionRepository.findAll(pageable).map(sessionMapper::toResponse);
    }

    private Gym findGym(Long id) {
        return gymRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gym " + id + " not found"));
    }

    private Trainer findTrainer(Long id) {
        return trainerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer " + id + " not found"));
    }

    private WorkoutType findWorkoutType(Long id) {
        return workoutTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workout type " + id + " not found"));
    }

}
