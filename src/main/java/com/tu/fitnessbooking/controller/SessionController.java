package com.tu.fitnessbooking.controller;

import java.time.LocalDate;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tu.fitnessbooking.dto.SessionRequest;
import com.tu.fitnessbooking.dto.SessionResponse;
import com.tu.fitnessbooking.service.SessionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
@Tag(name = "Training sessions", description = "Scheduled group training sessions with limited spots")
public class SessionController {

    private final SessionService sessionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a training session")
    @ApiResponse(responseCode = "201", description = "Training session created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Gym, trainer or workout type not found")
    @ApiResponse(responseCode = "409", description = "Capacity over the gym limit, or the trainer is busy or cannot lead this workout type")
    public SessionResponse create(@Valid @RequestBody SessionRequest request) {
        return sessionService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a training session")
    @ApiResponse(responseCode = "200", description = "Training session found")
    @ApiResponse(responseCode = "404", description = "Training session not found")
    public SessionResponse get(@PathVariable Long id) {
        return sessionService.get(id);
    }

    @GetMapping
    @Operation(summary = "List training sessions page by page")
    public PagedModel<SessionResponse> list(Pageable pageable) {
        return new PagedModel<>(sessionService.list(pageable));
    }

    @GetMapping("/search")
    @Operation(summary = "Search scheduled training sessions",
            description = "All filters are optional. The period includes both days.")
    @ApiResponse(responseCode = "200", description = "Matching sessions, the earliest first unless sort is given")
    @ApiResponse(responseCode = "400", description = "Invalid parameter or the period ends before it starts")
    public PagedModel<SessionResponse> search(@RequestParam(required = false) String city,
            @RequestParam(required = false) Long workoutTypeId, @RequestParam(required = false) Long trainerId,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "false") boolean onlyAvailable,
            @PageableDefault(sort = "startsAt") Pageable pageable) {
        return new PagedModel<>(
                sessionService.search(city, workoutTypeId, trainerId, from, to, onlyAvailable, pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a scheduled training session", description = "Taken spots are kept when the capacity changes.")
    @ApiResponse(responseCode = "200", description = "Training session updated")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Training session, gym, trainer or workout type not found")
    @ApiResponse(responseCode = "409", description = "The session is not scheduled or the change breaks a scheduling rule")
    public SessionResponse update(@PathVariable Long id, @Valid @RequestBody SessionRequest request) {
        return sessionService.update(id, request);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a scheduled training session",
            description = "Cancels its active enrollments and gives the visits back to the members' cards.")
    @ApiResponse(responseCode = "200", description = "Training session cancelled")
    @ApiResponse(responseCode = "404", description = "Training session not found")
    @ApiResponse(responseCode = "409", description = "The session is already cancelled or completed")
    public SessionResponse cancel(@PathVariable Long id) {
        return sessionService.cancel(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a training session without enrollments")
    @ApiResponse(responseCode = "204", description = "Training session deleted")
    @ApiResponse(responseCode = "404", description = "Training session not found")
    @ApiResponse(responseCode = "409", description = "The training session has enrollments")
    public void delete(@PathVariable Long id) {
        sessionService.delete(id);
    }

}
