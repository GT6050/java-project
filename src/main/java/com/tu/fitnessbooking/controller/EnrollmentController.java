package com.tu.fitnessbooking.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.service.EnrollmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "Enrollments", description = "Members enrolled in training sessions")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @GetMapping("/api/enrollments/{id}")
    @Operation(summary = "Get an enrollment with its session and card")
    @ApiResponse(responseCode = "200", description = "Enrollment found")
    @ApiResponse(responseCode = "404", description = "Enrollment not found")
    public EnrollmentResponse get(@PathVariable Long id) {
        return enrollmentService.get(id);
    }

    @GetMapping("/api/members/{memberId}/enrollments")
    @Operation(summary = "List the enrollments of a member page by page")
    @ApiResponse(responseCode = "200", description = "Enrollments of the member")
    @ApiResponse(responseCode = "404", description = "Member not found")
    public PagedModel<EnrollmentResponse> listForMember(@PathVariable Long memberId, Pageable pageable) {
        return new PagedModel<>(enrollmentService.listForMember(memberId, pageable));
    }

    @GetMapping("/api/sessions/{sessionId}/enrollments")
    @Operation(summary = "List the enrollments of a training session page by page")
    @ApiResponse(responseCode = "200", description = "Enrollments of the session")
    @ApiResponse(responseCode = "404", description = "Training session not found")
    public PagedModel<EnrollmentResponse> listForSession(@PathVariable Long sessionId, Pageable pageable) {
        return new PagedModel<>(enrollmentService.listForSession(sessionId, pageable));
    }

}
