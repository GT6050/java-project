package com.tu.fitnessbooking.service;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final TrainingSessionRepository sessionRepository;
    private final GymRepository gymRepository;
    private final TrainerRepository trainerRepository;
    private final WorkoutTypeRepository workoutTypeRepository;
    private final SessionMapper sessionMapper;
    private final EnrollmentService enrollmentService;

    @Transactional
    public SessionResponse create(SessionRequest request) {
        TrainingSession session = new TrainingSession();
        apply(request, session, 0);
        return sessionMapper.toResponse(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public SessionResponse get(Long id) {
        return sessionRepository.findWithDetailsById(id)
                .map(sessionMapper::toResponse)
                .orElseThrow(() -> notFound(id));
    }

    @Transactional(readOnly = true)
    public Page<SessionResponse> list(Pageable pageable) {
        return sessionRepository.findAll(pageable).map(sessionMapper::toResponse);
    }

    // Every filter is optional and the last day of the period is included
    @Transactional(readOnly = true)
    public Page<SessionResponse> search(String city, Long workoutTypeId, Long trainerId, LocalDate from, LocalDate to,
            boolean onlyAvailable, Pageable pageable) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new BadRequestException("The end of the period is before its start");
        }
        return sessionRepository.search(StringUtils.hasText(city) ? city.trim() : null, workoutTypeId, trainerId,
                from == null ? null : from.atStartOfDay(), to == null ? null : to.plusDays(1).atStartOfDay(),
                onlyAvailable, pageable).map(sessionMapper::toResponse);
    }

    @Transactional
    public SessionResponse update(Long id, SessionRequest request) {
        TrainingSession session = findScheduledForUpdate(id);
        apply(request, session, session.getCapacity() - session.getAvailableSpots());
        return sessionMapper.toResponse(sessionRepository.saveAndFlush(session));
    }

    // One transaction, so the session is never cancelled without giving the visits back
    @Transactional
    public SessionResponse cancel(Long id) {
        TrainingSession session = findScheduledForUpdate(id);
        session.setStatus(SessionStatus.CANCELLED);
        enrollmentService.cancelAllForSession(id);
        return sessionMapper.toResponse(session);
    }

    // Cancelled enrollments free their spot but still reference the session, the foreign key rejects those
    @Transactional
    public void delete(Long id) {
        TrainingSession session = findForUpdate(id);
        if (session.getAvailableSpots() < session.getCapacity()) {
            throw new ConflictException("Training session " + id + " has enrollments");
        }
        sessionRepository.delete(session);
    }

    private void apply(SessionRequest request, TrainingSession session, int takenSpots) {
        Gym gym = findGym(request.gymId());
        // The lock keeps two requests from giving the trainer overlapping sessions at the same time
        Trainer trainer = findTrainerForUpdate(request.trainerId());
        WorkoutType workoutType = findWorkoutType(request.workoutTypeId());

        if (request.capacity() > gym.getMaxCapacity()) {
            throw new ConflictException("Capacity is over the gym limit of " + gym.getMaxCapacity());
        }
        if (request.capacity() < takenSpots) {
            throw new ConflictException("Capacity is below the " + takenSpots + " taken spots");
        }
        if (trainer.getWorkoutTypes().stream().noneMatch(type -> type.getId().equals(workoutType.getId()))) {
            throw new ConflictException("Trainer " + trainer.getId() + " cannot lead " + workoutType.getName());
        }
        if (sessionRepository.existsOverlapping(trainer.getId(), request.startsAt(), request.endsAt(),
                session.getId())) {
            throw new ConflictException("Trainer " + trainer.getId() + " has another session at this time");
        }

        session.setGym(gym);
        session.setTrainer(trainer);
        session.setWorkoutType(workoutType);
        session.setStartsAt(request.startsAt());
        session.setEndsAt(request.endsAt());
        session.setCapacity(request.capacity());
        session.setAvailableSpots(request.capacity() - takenSpots);
    }

    private TrainingSession findScheduledForUpdate(Long id) {
        TrainingSession session = findForUpdate(id);
        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new ConflictException("Training session " + id + " is " + session.getStatus());
        }
        return session;
    }

    private TrainingSession findForUpdate(Long id) {
        return sessionRepository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
    }

    private ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Training session " + id + " not found");
    }

    private Gym findGym(Long id) {
        return gymRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gym " + id + " not found"));
    }

    private Trainer findTrainerForUpdate(Long id) {
        return trainerRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer " + id + " not found"));
    }

    private WorkoutType findWorkoutType(Long id) {
        return workoutTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workout type " + id + " not found"));
    }

}
