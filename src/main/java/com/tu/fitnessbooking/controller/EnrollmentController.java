package com.tu.fitnessbooking.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.service.EnrollmentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @GetMapping("/api/enrollments/{id}")
    public EnrollmentResponse get(@PathVariable Long id) {
        return enrollmentService.get(id);
    }

    @GetMapping("/api/members/{memberId}/enrollments")
    public PagedModel<EnrollmentResponse> listForMember(@PathVariable Long memberId, Pageable pageable) {
        return new PagedModel<>(enrollmentService.listForMember(memberId, pageable));
    }

    @GetMapping("/api/sessions/{sessionId}/enrollments")
    public PagedModel<EnrollmentResponse> listForSession(@PathVariable Long sessionId, Pageable pageable) {
        return new PagedModel<>(enrollmentService.listForSession(sessionId, pageable));
    }

}
