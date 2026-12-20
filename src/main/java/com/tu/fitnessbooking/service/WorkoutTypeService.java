package com.tu.fitnessbooking.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.WorkoutTypeRequest;
import com.tu.fitnessbooking.dto.WorkoutTypeResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.WorkoutTypeMapper;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.TrainerRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;
import com.tu.fitnessbooking.repository.WorkoutTypeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WorkoutTypeService {

    private final WorkoutTypeRepository workoutTypeRepository;
    private final TrainerRepository trainerRepository;
    private final TrainingSessionRepository sessionRepository;
    private final WorkoutTypeMapper workoutTypeMapper;

    @Transactional
    public WorkoutTypeResponse create(WorkoutTypeRequest request) {
        if (workoutTypeRepository.existsByName(request.name())) {
            throw duplicateName(request.name());
        }
        return workoutTypeMapper.toResponse(workoutTypeRepository.save(workoutTypeMapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public WorkoutTypeResponse get(Long id) {
        return workoutTypeMapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public Page<WorkoutTypeResponse> list(Pageable pageable) {
        return workoutTypeRepository.findAll(pageable).map(workoutTypeMapper::toResponse);
    }

    @Transactional
    public WorkoutTypeResponse update(Long id, WorkoutTypeRequest request) {
        WorkoutType workoutType = find(id);
        if (workoutTypeRepository.existsByNameAndIdNot(request.name(), id)) {
            throw duplicateName(request.name());
        }
        workoutTypeMapper.updateEntity(request, workoutType);
        return workoutTypeMapper.toResponse(workoutTypeRepository.saveAndFlush(workoutType));
    }

    @Transactional
    public void delete(Long id) {
        WorkoutType workoutType = find(id);
        if (trainerRepository.existsByWorkoutTypesId(id)) {
            throw new ConflictException("Workout type " + id + " is assigned to trainers");
        }
        if (sessionRepository.existsByWorkoutTypeId(id)) {
            throw new ConflictException("Workout type " + id + " has training sessions");
        }
        workoutTypeRepository.delete(workoutType);
    }

    private WorkoutType find(Long id) {
        return workoutTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workout type " + id + " not found"));
    }

    private ConflictException duplicateName(String name) {
        return new ConflictException("Workout type with name '" + name + "' already exists");
    }

}
