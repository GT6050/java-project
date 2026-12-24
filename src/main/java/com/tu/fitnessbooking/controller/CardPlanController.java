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

import com.tu.fitnessbooking.dto.CardPlanRequest;
import com.tu.fitnessbooking.dto.CardPlanResponse;
import com.tu.fitnessbooking.service.CardPlanService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/card-plans")
@RequiredArgsConstructor
public class CardPlanController {

    private final CardPlanService cardPlanService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardPlanResponse create(@Valid @RequestBody CardPlanRequest request) {
        return cardPlanService.create(request);
    }

    @GetMapping("/{id}")
    public CardPlanResponse get(@PathVariable Long id) {
        return cardPlanService.get(id);
    }

    @GetMapping
    public PagedModel<CardPlanResponse> list(Pageable pageable) {
        return new PagedModel<>(cardPlanService.list(pageable));
    }

    @PutMapping("/{id}")
    public CardPlanResponse update(@PathVariable Long id, @Valid @RequestBody CardPlanRequest request) {
        return cardPlanService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        cardPlanService.delete(id);
    }

}
