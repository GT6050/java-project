package com.tu.fitnessbooking.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.EnrollmentMapper;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final MemberRepository memberRepository;
    private final TrainingSessionRepository sessionRepository;
    private final EnrollmentMapper enrollmentMapper;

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
            throw new ResourceNotFoundException("Training session " + sessionId + " not found");
        }
        return enrollmentRepository.findByTrainingSessionId(sessionId, pageable).map(enrollmentMapper::toResponse);
    }

}
