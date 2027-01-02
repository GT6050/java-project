package com.tu.fitnessbooking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.fitnessbooking.dto.EnrollmentRequest;
import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.service.EnrollmentService;

@WebMvcTest(EnrollmentController.class)
@ActiveProfiles("test")
class EnrollmentControllerTest {

    private static final String REQUEST = "{\"memberId\":1,\"sessionId\":3}";
    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EnrollmentService enrollmentService;

    static Stream<String> enrollConflicts() {
        return Stream.of("No free spots", "No valid membership card",
                "Member 1 is already enrolled in this session", "Member 1 already has 2 enrollments on 2027-01-05",
                "Training session 3 is CANCELLED");
    }

    @Test
    void enrollReturns201WithTheEnrollment() throws Exception {
        when(enrollmentService.enroll(any(EnrollmentRequest.class))).thenReturn(enrollment(EnrollmentStatus.ENROLLED));

        mockMvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("ENROLLED"))
                .andExpect(jsonPath("$.sessionStartsAt").value("2027-01-05T18:00:00"))
                .andExpect(jsonPath("$.gymName").value("Center"))
                .andExpect(jsonPath("$.cardPlanName").value("Standard 8"));
    }

    @Test
    void enrollWithoutIdsReturns400WithBothFields() throws Exception {
        mockMvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.memberId").exists())
                .andExpect(jsonPath("$.errors.sessionId").exists());
        verifyNoInteractions(enrollmentService);
    }

    @Test
    void enrollWithBrokenJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON).content("{\"memberId\":"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(enrollmentService);
    }

    @Test
    void enrollForUnknownMemberReturns404() throws Exception {
        when(enrollmentService.enroll(any(EnrollmentRequest.class)))
                .thenThrow(new ResourceNotFoundException("Member 1 not found"));

        mockMvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Member 1 not found"));
    }

    @ParameterizedTest
    @MethodSource("enrollConflicts")
    void enrollConflictReturns409WithTheReason(String reason) throws Exception {
        when(enrollmentService.enroll(any(EnrollmentRequest.class))).thenThrow(new ConflictException(reason));

        mockMvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(reason));
    }

    @Test
    void cancelReturnsTheCancelledEnrollment() throws Exception {
        EnrollmentResponse cancelled = enrollment(EnrollmentStatus.CANCELLED);
        when(enrollmentService.cancel(7L)).thenReturn(cancelled);

        mockMvc.perform(post("/api/enrollments/7/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelTwiceReturns409() throws Exception {
        when(enrollmentService.cancel(7L)).thenThrow(new ConflictException("Enrollment 7 is CANCELLED"));

        mockMvc.perform(post("/api/enrollments/7/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Enrollment 7 is CANCELLED"));
    }

    @Test
    void cancelUnknownEnrollmentReturns404() throws Exception {
        when(enrollmentService.cancel(9L)).thenThrow(new ResourceNotFoundException("Enrollment 9 not found"));

        mockMvc.perform(post("/api/enrollments/9/cancel")).andExpect(status().isNotFound());
    }

    @Test
    void checkInReturnsTheAttendedEnrollment() throws Exception {
        when(enrollmentService.checkIn(7L)).thenReturn(enrollment(EnrollmentStatus.ATTENDED));

        mockMvc.perform(post("/api/enrollments/7/check-in"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATTENDED"));
    }

    @Test
    void checkInOutsideTheWindowReturns409() throws Exception {
        when(enrollmentService.checkIn(7L)).thenThrow(
                new ConflictException("Check-in is open from 15 minutes before the start until the end"));

        mockMvc.perform(post("/api/enrollments/7/check-in"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Check-in is open from 15 minutes before the start until the end"));
    }

    @Test
    void getReturnsTheEnrollment() throws Exception {
        when(enrollmentService.get(7L)).thenReturn(enrollment(EnrollmentStatus.ENROLLED));

        mockMvc.perform(get("/api/enrollments/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberName").value("Ivan Petrov"));
    }

    @Test
    void getUnknownEnrollmentReturns404() throws Exception {
        when(enrollmentService.get(9L)).thenThrow(new ResourceNotFoundException("Enrollment 9 not found"));

        mockMvc.perform(get("/api/enrollments/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Enrollment 9 not found"));
    }

    @Test
    void listForMemberReturnsAPage() throws Exception {
        when(enrollmentService.listForMember(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(enrollment(EnrollmentStatus.ENROLLED)), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/members/1/enrollments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void listForUnknownSessionReturns404() throws Exception {
        when(enrollmentService.listForSession(eq(9L), any(Pageable.class)))
                .thenThrow(new ResourceNotFoundException("Training session 9 not found"));

        mockMvc.perform(get("/api/sessions/9/enrollments")).andExpect(status().isNotFound());
    }

    private EnrollmentResponse enrollment(EnrollmentStatus status) {
        return new EnrollmentResponse(7L, status, 1L, "Ivan Petrov", 3L, START, START.plusHours(1), "Yoga", "Center",
                5L, "Standard 8", status == EnrollmentStatus.CANCELLED ? START.minusHours(3) : null,
                status == EnrollmentStatus.ATTENDED ? START.minusMinutes(10) : null,
                Instant.parse("2027-01-03T10:00:00Z"));
    }

}
