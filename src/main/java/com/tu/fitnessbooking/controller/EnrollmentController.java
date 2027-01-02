package com.tu.fitnessbooking.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tu.fitnessbooking.dto.EnrollmentRequest;
import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.service.EnrollmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "Enrollments", description = "Members enrolled in training sessions")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping("/api/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enroll a member in a training session",
            description = "Takes one spot of the session and one visit of the member's card that expires first.")
    @ApiResponse(responseCode = "201", description = "Member enrolled")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Member or training session not found")
    @ApiResponse(responseCode = "409", description = "No free spots, no valid card, already enrolled, "
            + "or the session is cancelled or has started")
    public EnrollmentResponse enroll(@Valid @RequestBody EnrollmentRequest request) {
        return enrollmentService.enroll(request);
    }

    @PostMapping("/api/enrollments/{id}/cancel")
    @Operation(summary = "Cancel an enrollment",
            description = "Frees the spot. The visit goes back to the card only when the member cancels more than "
                    + "fitness.cancel-deadline-hours (2 by default) before the start, otherwise the enrollment "
                    + "becomes LATE_CANCELLED.")
    @ApiResponse(responseCode = "200", description = "Enrollment cancelled")
    @ApiResponse(responseCode = "404", description = "Enrollment not found")
    @ApiResponse(responseCode = "409", description = "The enrollment is not active or the session has started")
    public EnrollmentResponse cancel(@PathVariable Long id) {
        return enrollmentService.cancel(id);
    }

    @PostMapping("/api/enrollments/{id}/check-in")
    @Operation(summary = "Mark that the member came to the session",
            description = "Open from 15 minutes before the start until the end of the session.")
    @ApiResponse(responseCode = "200", description = "Member checked in")
    @ApiResponse(responseCode = "404", description = "Enrollment not found")
    @ApiResponse(responseCode = "409", description = "The enrollment is not active or check-in is not open")
    public EnrollmentResponse checkIn(@PathVariable Long id) {
        return enrollmentService.checkIn(id);
    }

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
