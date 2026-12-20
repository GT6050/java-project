package com.tu.fitnessbooking.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.GymRequest;
import com.tu.fitnessbooking.dto.GymResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.GymMapper;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.repository.GymRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GymService {

    private final GymRepository gymRepository;
    private final TrainingSessionRepository sessionRepository;
    private final GymMapper gymMapper;

    @Transactional
    public GymResponse create(GymRequest request) {
        return gymMapper.toResponse(gymRepository.save(gymMapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public GymResponse get(Long id) {
        return gymMapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public Page<GymResponse> list(Pageable pageable) {
        return gymRepository.findAll(pageable).map(gymMapper::toResponse);
    }

    @Transactional
    public GymResponse update(Long id, GymRequest request) {
        Gym gym = find(id);
        gymMapper.updateEntity(request, gym);
        return gymMapper.toResponse(gymRepository.saveAndFlush(gym));
    }

    @Transactional
    public void delete(Long id) {
        Gym gym = find(id);
        if (sessionRepository.existsByGymId(id)) {
            throw new ConflictException("Gym " + id + " has training sessions");
        }
        gymRepository.delete(gym);
    }

    private Gym find(Long id) {
        return gymRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gym " + id + " not found"));
    }

}
