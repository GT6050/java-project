package com.tu.fitnessbooking.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.TrainerRequest;
import com.tu.fitnessbooking.dto.TrainerResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.TrainerMapper;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.Trainer;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TrainerService {

    private final TrainerRepository trainerRepository;
    private final WorkoutTypeRepository workoutTypeRepository;
    private final TrainingSessionRepository sessionRepository;
    private final TrainerMapper trainerMapper;
    private final Clock clock;

    @Transactional
    public TrainerResponse create(TrainerRequest request) {
        if (trainerRepository.existsByEmail(request.email())) {
            throw duplicateEmail(request.email());
        }
        Trainer trainer = trainerMapper.toEntity(request);
        trainer.setWorkoutTypes(findWorkoutTypes(request.workoutTypeIds()));
        return trainerMapper.toResponse(trainerRepository.save(trainer));
    }

    @Transactional(readOnly = true)
    public TrainerResponse get(Long id) {
        return trainerMapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public Page<TrainerResponse> list(Pageable pageable) {
        return trainerRepository.findAll(pageable).map(trainerMapper::toResponse);
    }

    @Transactional
    public TrainerResponse update(Long id, TrainerRequest request) {
        Trainer trainer = trainerRepository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        if (trainerRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw duplicateEmail(request.email());
        }
        if (sessionRepository.existsByTrainerIdAndWorkoutTypeIdNotInAndStatusAndStartsAtAfter(id,
                request.workoutTypeIds(), SessionStatus.SCHEDULED, LocalDateTime.now(clock))) {
            throw new ConflictException("Trainer " + id + " has upcoming sessions of a removed workout type");
        }
        trainerMapper.updateEntity(request, trainer);
        trainer.setWorkoutTypes(findWorkoutTypes(request.workoutTypeIds()));
        return trainerMapper.toResponse(trainerRepository.saveAndFlush(trainer));
    }

    @Transactional
    public void delete(Long id) {
        Trainer trainer = find(id);
        if (sessionRepository.existsByTrainerId(id)) {
            throw new ConflictException("Trainer " + id + " has training sessions");
        }
        trainerRepository.delete(trainer);
    }

    private Trainer find(Long id) {
        return trainerRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    private ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Trainer " + id + " not found");
    }

    private Set<WorkoutType> findWorkoutTypes(Set<Long> ids) {
        List<WorkoutType> found = workoutTypeRepository.findAllById(ids);
        if (found.size() != ids.size()) {
            Set<Long> missing = new HashSet<>(ids);
            found.forEach(workoutType -> missing.remove(workoutType.getId()));
            throw new ResourceNotFoundException("Workout types " + missing + " not found");
        }
        return new HashSet<>(found);
    }

    private ConflictException duplicateEmail(String email) {
        return new ConflictException("Trainer with email '" + email + "' already exists");
    }

}
