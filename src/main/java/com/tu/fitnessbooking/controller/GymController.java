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

import com.tu.fitnessbooking.dto.GymRequest;
import com.tu.fitnessbooking.dto.GymResponse;
import com.tu.fitnessbooking.service.GymService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/gyms")
@RequiredArgsConstructor
@Tag(name = "Gyms", description = "Gyms of the fitness club")
public class GymController {

    private final GymService gymService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a gym")
    @ApiResponse(responseCode = "201", description = "Gym created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public GymResponse create(@Valid @RequestBody GymRequest request) {
        return gymService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a gym")
    @ApiResponse(responseCode = "200", description = "Gym found")
    @ApiResponse(responseCode = "404", description = "Gym not found")
    public GymResponse get(@PathVariable Long id) {
        return gymService.get(id);
    }

    @GetMapping
    @Operation(summary = "List gyms page by page")
    public PagedModel<GymResponse> list(Pageable pageable) {
        return new PagedModel<>(gymService.list(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a gym")
    @ApiResponse(responseCode = "200", description = "Gym updated")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Gym not found")
    public GymResponse update(@PathVariable Long id, @Valid @RequestBody GymRequest request) {
        return gymService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a gym")
    @ApiResponse(responseCode = "204", description = "Gym deleted")
    @ApiResponse(responseCode = "404", description = "Gym not found")
    @ApiResponse(responseCode = "409", description = "The gym has training sessions")
    public void delete(@PathVariable Long id) {
        gymService.delete(id);
    }

}
