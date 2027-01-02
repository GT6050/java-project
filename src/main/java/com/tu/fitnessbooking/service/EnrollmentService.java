package com.tu.fitnessbooking.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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

    static final int DAILY_LIMIT = 2;
    private static final List<EnrollmentStatus> COUNTED_FOR_LIMIT = List.of(EnrollmentStatus.ENROLLED,
            EnrollmentStatus.ATTENDED);

    private final EnrollmentRepository enrollmentRepository;
    private final MemberRepository memberRepository;
    private final TrainingSessionRepository sessionRepository;
    private final MembershipCardRepository cardRepository;
    private final EnrollmentMapper enrollmentMapper;
    private final CancellationPolicy cancellationPolicy;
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

        LocalDate day = session.getStartsAt().toLocalDate();
        MembershipCard card = lockUsableCard(member.getId(), day);
        // Counted after the card lock, so two enrollments of the member with the same card run one after the other
        long sameDay = enrollmentRepository.countForMemberOnDay(member.getId(), COUNTED_FOR_LIMIT,
                day.atStartOfDay(), day.plusDays(1).atStartOfDay());
        if (sameDay >= DAILY_LIMIT) {
            throw new ConflictException("Member " + member.getId() + " already has " + DAILY_LIMIT
                    + " enrollments on " + day);
        }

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

    @Transactional
    public EnrollmentResponse cancel(Long id) {
        EnrollmentRepository.LockKeys keys = findLockKeys(id);
        TrainingSession session = sessionRepository.findByIdForUpdate(keys.getSessionId())
                .orElseThrow(() -> sessionNotFound(keys.getSessionId()));
        MembershipCard card = cardRepository.findByIdForUpdate(keys.getCardId())
                .orElseThrow(() -> new ResourceNotFoundException("Membership card " + keys.getCardId() + " not found"));
        Enrollment enrollment = lockEnrollment(id);
        if (!enrollment.getMembershipCard().getId().equals(card.getId())) {
            throw new ConflictException("Enrollment " + id + " was changed by another request, try again");
        }
        requireEnrolled(enrollment);

        LocalDateTime now = LocalDateTime.now(clock);
        if (!session.getStartsAt().isAfter(now)) {
            throw new ConflictException("Training session " + session.getId() + " has already started");
        }
        session.setAvailableSpots(session.getAvailableSpots() + 1);
        if (cancellationPolicy.returnsVisit(now, session.getStartsAt())) {
            enrollment.setStatus(EnrollmentStatus.CANCELLED);
            returnVisit(card, now.toLocalDate());
        } else {
            enrollment.setStatus(EnrollmentStatus.LATE_CANCELLED);
        }
        enrollment.setCancelledAt(now);
        return enrollmentMapper.toResponse(enrollmentRepository.saveAndFlush(enrollment));
    }

    @Transactional
    public EnrollmentResponse checkIn(Long id) {
        EnrollmentRepository.LockKeys keys = findLockKeys(id);
        TrainingSession session = sessionRepository.findByIdForUpdate(keys.getSessionId())
                .orElseThrow(() -> sessionNotFound(keys.getSessionId()));
        Enrollment enrollment = lockEnrollment(id);
        requireEnrolled(enrollment);

        LocalDateTime now = LocalDateTime.now(clock);
        if (!cancellationPolicy.allowsCheckIn(now, session.getStartsAt(), session.getEndsAt())) {
            throw new ConflictException("Check-in is open from 15 minutes before the start until the end");
        }
        enrollment.setStatus(EnrollmentStatus.ATTENDED);
        enrollment.setCheckedInAt(now);
        return enrollmentMapper.toResponse(enrollmentRepository.saveAndFlush(enrollment));
    }

    /**
     * Cancels every active enrollment of a session that is being cancelled and gives the visits back.
     * Runs inside the caller's transaction, which has already locked the session.
     *
     * @return the number of cancelled enrollments
     */
    @Transactional
    public int cancelAllForSession(Long sessionId) {
        TrainingSession session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> sessionNotFound(sessionId));
        // Cards are locked in id order, so two cancellations that share cards cannot block each other
        for (Long cardId : enrollmentRepository.findCardIds(sessionId, EnrollmentStatus.ENROLLED)) {
            cardRepository.findByIdForUpdate(cardId);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<Enrollment> enrollments = enrollmentRepository.findByTrainingSessionIdAndStatus(sessionId,
                EnrollmentStatus.ENROLLED);
        for (Enrollment enrollment : enrollments) {
            enrollment.setStatus(EnrollmentStatus.CANCELLED);
            enrollment.setCancelledAt(now);
            returnVisit(enrollment.getMembershipCard(), now.toLocalDate());
        }
        session.setAvailableSpots(session.getAvailableSpots() + enrollments.size());
        enrollmentRepository.flush();
        return enrollments.size();
    }

    /**
     * Marks a session that has ended as COMPLETED and the members who did not check in as NO_SHOW.
     * The visit is not given back.
     *
     * @return true if the session was completed by this call
     */
    @Transactional
    public boolean completeSession(Long sessionId) {
        TrainingSession session = sessionRepository.findByIdForUpdate(sessionId).orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);
        if (session == null || session.getStatus() != SessionStatus.SCHEDULED || session.getEndsAt().isAfter(now)) {
            return false;
        }
        session.setStatus(SessionStatus.COMPLETED);
        for (Enrollment enrollment : enrollmentRepository.findByTrainingSessionIdAndStatus(sessionId,
                EnrollmentStatus.ENROLLED)) {
            enrollment.setStatus(EnrollmentStatus.NO_SHOW);
        }
        enrollmentRepository.flush();
        return true;
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse get(Long id) {
        return enrollmentRepository.findWithDetailsById(id)
                .map(enrollmentMapper::toResponse)
                .orElseThrow(() -> enrollmentNotFound(id));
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

    private void returnVisit(MembershipCard card, LocalDate today) {
        card.setRemainingVisits(card.getRemainingVisits() + 1);
        if (card.getStatus() == CardStatus.USED_UP && !card.getValidUntil().isBefore(today)) {
            card.setStatus(CardStatus.ACTIVE);
        }
    }

    private EnrollmentRepository.LockKeys findLockKeys(Long id) {
        return enrollmentRepository.findLockKeys(id).orElseThrow(() -> enrollmentNotFound(id));
    }

    private Enrollment lockEnrollment(Long id) {
        return enrollmentRepository.findByIdForUpdate(id).orElseThrow(() -> enrollmentNotFound(id));
    }

    private void requireEnrolled(Enrollment enrollment) {
        if (enrollment.getStatus() != EnrollmentStatus.ENROLLED) {
            throw new ConflictException("Enrollment " + enrollment.getId() + " is " + enrollment.getStatus());
        }
    }

    private ResourceNotFoundException enrollmentNotFound(Long id) {
        return new ResourceNotFoundException("Enrollment " + id + " not found");
    }

    private boolean isCancelled(Enrollment enrollment) {
        return enrollment.getStatus() == EnrollmentStatus.CANCELLED
                || enrollment.getStatus() == EnrollmentStatus.LATE_CANCELLED;
    }

    private ResourceNotFoundException sessionNotFound(Long sessionId) {
        return new ResourceNotFoundException("Training session " + sessionId + " not found");
    }

}
