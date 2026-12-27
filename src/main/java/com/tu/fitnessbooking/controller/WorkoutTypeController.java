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

import com.tu.fitnessbooking.dto.WorkoutTypeRequest;
import com.tu.fitnessbooking.dto.WorkoutTypeResponse;
import com.tu.fitnessbooking.service.WorkoutTypeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/workout-types")
@RequiredArgsConstructor
@Tag(name = "Workout types", description = "Kinds of group training")
public class WorkoutTypeController {

    private final WorkoutTypeService workoutTypeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a workout type")
    @ApiResponse(responseCode = "201", description = "Workout type created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "409", description = "A workout type with this name already exists")
    public WorkoutTypeResponse create(@Valid @RequestBody WorkoutTypeRequest request) {
        return workoutTypeService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a workout type")
    @ApiResponse(responseCode = "200", description = "Workout type found")
    @ApiResponse(responseCode = "404", description = "Workout type not found")
    public WorkoutTypeResponse get(@PathVariable Long id) {
        return workoutTypeService.get(id);
    }

    @GetMapping
    @Operation(summary = "List workout types page by page")
    public PagedModel<WorkoutTypeResponse> list(Pageable pageable) {
        return new PagedModel<>(workoutTypeService.list(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a workout type")
    @ApiResponse(responseCode = "200", description = "Workout type updated")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Workout type not found")
    @ApiResponse(responseCode = "409", description = "Another workout type already uses this name")
    public WorkoutTypeResponse update(@PathVariable Long id, @Valid @RequestBody WorkoutTypeRequest request) {
        return workoutTypeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a workout type")
    @ApiResponse(responseCode = "204", description = "Workout type deleted")
    @ApiResponse(responseCode = "404", description = "Workout type not found")
    @ApiResponse(responseCode = "409", description = "The workout type is assigned to trainers or has training sessions")
    public void delete(@PathVariable Long id) {
        workoutTypeService.delete(id);
    }

}
