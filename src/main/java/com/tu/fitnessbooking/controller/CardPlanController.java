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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/card-plans")
@RequiredArgsConstructor
@Tag(name = "Card plans", description = "Kinds of membership cards the club sells")
public class CardPlanController {

    private final CardPlanService cardPlanService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a card plan")
    @ApiResponse(responseCode = "201", description = "Card plan created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "409", description = "A card plan with this name already exists")
    public CardPlanResponse create(@Valid @RequestBody CardPlanRequest request) {
        return cardPlanService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a card plan")
    @ApiResponse(responseCode = "200", description = "Card plan found")
    @ApiResponse(responseCode = "404", description = "Card plan not found")
    public CardPlanResponse get(@PathVariable Long id) {
        return cardPlanService.get(id);
    }

    @GetMapping
    @Operation(summary = "List card plans page by page")
    public PagedModel<CardPlanResponse> list(Pageable pageable) {
        return new PagedModel<>(cardPlanService.list(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a card plan", description = "Cards that were already sold keep their own values.")
    @ApiResponse(responseCode = "200", description = "Card plan updated")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Card plan not found")
    @ApiResponse(responseCode = "409", description = "Another card plan already uses this name")
    public CardPlanResponse update(@PathVariable Long id, @Valid @RequestBody CardPlanRequest request) {
        return cardPlanService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a card plan",
            description = "A plan with sold cards is not deleted but taken off sale (active = false).")
    @ApiResponse(responseCode = "204", description = "Card plan deleted or taken off sale")
    @ApiResponse(responseCode = "404", description = "Card plan not found")
    public void delete(@PathVariable Long id) {
        cardPlanService.delete(id);
    }

}
