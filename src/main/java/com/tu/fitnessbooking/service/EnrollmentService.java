package com.tu.fitnessbooking.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.EnrollmentRequest;
import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.EnrollmentMapper;
import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final MemberRepository memberRepository;
    private final TrainingSessionRepository sessionRepository;
    private final MembershipCardRepository cardRepository;
    private final EnrollmentMapper enrollmentMapper;
    private final Clock clock;

    /**
     * Locks the session first and the card second, the same order as every other change of spots
     * and visits, so two requests for the last spot or the last visit run one after the other.
     */
    @Transactional
    public EnrollmentResponse enroll(EnrollmentRequest request) {
        Member member = memberRepository.findById(request.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member " + request.memberId() + " not found"));
        TrainingSession session = sessionRepository.findByIdForUpdate(request.sessionId())
                .orElseThrow(() -> sessionNotFound(request.sessionId()));

        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new ConflictException("Training session " + session.getId() + " is " + session.getStatus());
        }
        if (!session.getStartsAt().isAfter(LocalDateTime.now(clock))) {
            throw new ConflictException("Training session " + session.getId() + " has already started");
        }
        Optional<Enrollment> previous = enrollmentRepository
                .findByMemberIdAndTrainingSessionId(member.getId(), session.getId());
        if (previous.isPresent() && !isCancelled(previous.get())) {
            throw new ConflictException("Member " + member.getId() + " is already enrolled in this session");
        }
        if (session.getAvailableSpots() == 0) {
            throw new ConflictException("No free spots");
        }

        MembershipCard card = lockUsableCard(member.getId(), session.getStartsAt().toLocalDate());

        session.setAvailableSpots(session.getAvailableSpots() - 1);
        card.setRemainingVisits(card.getRemainingVisits() - 1);
        if (card.getRemainingVisits() == 0) {
            card.setStatus(CardStatus.USED_UP);
        }

        // The unique member and session pair allows one row, so a cancelled one is used again
        Enrollment enrollment = previous.orElseGet(Enrollment::new);
        enrollment.setMember(member);
        enrollment.setTrainingSession(session);
        enrollment.setMembershipCard(card);
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        enrollment.setCancelledAt(null);
        enrollment.setCheckedInAt(null);
        return enrollmentMapper.toResponse(enrollmentRepository.saveAndFlush(enrollment));
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse get(Long id) {
        return enrollmentRepository.findWithDetailsById(id)
                .map(enrollmentMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public Page<EnrollmentResponse> listForMember(Long memberId, Pageable pageable) {
        if (!memberRepository.existsById(memberId)) {
            throw new ResourceNotFoundException("Member " + memberId + " not found");
        }
        return enrollmentRepository.findByMemberId(memberId, pageable).map(enrollmentMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<EnrollmentResponse> listForSession(Long sessionId, Pageable pageable) {
        if (!sessionRepository.existsById(sessionId)) {
            throw sessionNotFound(sessionId);
        }
        return enrollmentRepository.findByTrainingSessionId(sessionId, pageable).map(enrollmentMapper::toResponse);
    }

    // The card expiring first is used. Its values are checked again after the lock, because
    // another enrollment may have taken the last visit in the meantime.
    private MembershipCard lockUsableCard(Long memberId, LocalDate day) {
        for (Long cardId : cardRepository.findUsableCardIds(memberId, day)) {
            MembershipCard card = cardRepository.findByIdForUpdate(cardId).orElse(null);
            if (card != null && isUsable(card, day)) {
                return card;
            }
        }
        throw new ConflictException("No valid membership card");
    }

    private boolean isUsable(MembershipCard card, LocalDate day) {
        return card.getStatus() == CardStatus.ACTIVE
                && card.getRemainingVisits() > 0
                && !card.getValidFrom().isAfter(day)
                && !card.getValidUntil().isBefore(day);
    }

    private boolean isCancelled(Enrollment enrollment) {
        return enrollment.getStatus() == EnrollmentStatus.CANCELLED
                || enrollment.getStatus() == EnrollmentStatus.LATE_CANCELLED;
    }

    private ResourceNotFoundException sessionNotFound(Long sessionId) {
        return new ResourceNotFoundException("Training session " + sessionId + " not found");
    }

}
