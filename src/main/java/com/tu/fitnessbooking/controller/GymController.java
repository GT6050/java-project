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

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/gyms")
@RequiredArgsConstructor
public class GymController {

    private final GymService gymService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GymResponse create(@Valid @RequestBody GymRequest request) {
        return gymService.create(request);
    }

    @GetMapping("/{id}")
    public GymResponse get(@PathVariable Long id) {
        return gymService.get(id);
    }

    @GetMapping
    public PagedModel<GymResponse> list(Pageable pageable) {
        return new PagedModel<>(gymService.list(pageable));
    }

    @PutMapping("/{id}")
    public GymResponse update(@PathVariable Long id, @Valid @RequestBody GymRequest request) {
        return gymService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        gymService.delete(id);
    }

}
