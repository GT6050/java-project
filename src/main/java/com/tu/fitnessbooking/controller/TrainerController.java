package com.tu.fitnessbooking.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tu.fitnessbooking.dto.TrainerRequest;
import com.tu.fitnessbooking.dto.TrainerResponse;
import com.tu.fitnessbooking.service.TrainerService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/trainers")
@RequiredArgsConstructor
@Tag(name = "Trainers", description = "Trainers and the workout types they can lead")
public class TrainerController {

    private final TrainerService trainerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a trainer")
    @ApiResponse(responseCode = "201", description = "Trainer created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Workout type not found")
    @ApiResponse(responseCode = "409", description = "A trainer with this email already exists")
    public TrainerResponse create(@Valid @RequestBody TrainerRequest request) {
        return trainerService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a trainer")
    @ApiResponse(responseCode = "200", description = "Trainer found")
    @ApiResponse(responseCode = "404", description = "Trainer not found")
    public TrainerResponse get(@PathVariable Long id) {
        return trainerService.get(id);
    }

    @GetMapping
    @Operation(summary = "List trainers page by page")
    public PagedModel<TrainerResponse> list(Pageable pageable) {
        return new PagedModel<>(trainerService.list(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a trainer")
    @ApiResponse(responseCode = "200", description = "Trainer updated")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Trainer or workout type not found")
    @ApiResponse(responseCode = "409", description = "Another trainer already uses this email, or a removed workout type has upcoming sessions")
    public TrainerResponse update(@PathVariable Long id, @Valid @RequestBody TrainerRequest request) {
        return trainerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a trainer")
    @ApiResponse(responseCode = "204", description = "Trainer deleted")
    @ApiResponse(responseCode = "404", description = "Trainer not found")
    @ApiResponse(responseCode = "409", description = "The trainer has training sessions")
    public void delete(@PathVariable Long id) {
        trainerService.delete(id);
    }

}
