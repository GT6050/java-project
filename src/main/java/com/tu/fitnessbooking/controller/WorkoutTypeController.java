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

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/workout-types")
@RequiredArgsConstructor
public class WorkoutTypeController {

    private final WorkoutTypeService workoutTypeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutTypeResponse create(@Valid @RequestBody WorkoutTypeRequest request) {
        return workoutTypeService.create(request);
    }

    @GetMapping("/{id}")
    public WorkoutTypeResponse get(@PathVariable Long id) {
        return workoutTypeService.get(id);
    }

    @GetMapping
    public PagedModel<WorkoutTypeResponse> list(Pageable pageable) {
        return new PagedModel<>(workoutTypeService.list(pageable));
    }

    @PutMapping("/{id}")
    public WorkoutTypeResponse update(@PathVariable Long id, @Valid @RequestBody WorkoutTypeRequest request) {
        return workoutTypeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        workoutTypeService.delete(id);
    }

}
