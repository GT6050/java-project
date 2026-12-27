package com.tu.fitnessbooking.controller;

import java.util.List;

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

import com.tu.fitnessbooking.dto.CardPurchaseRequest;
import com.tu.fitnessbooking.dto.MemberRequest;
import com.tu.fitnessbooking.dto.MemberResponse;
import com.tu.fitnessbooking.dto.MembershipCardResponse;
import com.tu.fitnessbooking.service.MemberService;
import com.tu.fitnessbooking.service.MembershipCardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
@Tag(name = "Members", description = "Club members and the membership cards they buy")
public class MemberController {

    private final MemberService memberService;
    private final MembershipCardService cardService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a member")
    @ApiResponse(responseCode = "201", description = "Member created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "409", description = "A member with this email already exists")
    public MemberResponse create(@Valid @RequestBody MemberRequest request) {
        return memberService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a member")
    @ApiResponse(responseCode = "200", description = "Member found")
    @ApiResponse(responseCode = "404", description = "Member not found")
    public MemberResponse get(@PathVariable Long id) {
        return memberService.get(id);
    }

    @GetMapping
    @Operation(summary = "List members page by page")
    public PagedModel<MemberResponse> list(Pageable pageable) {
        return new PagedModel<>(memberService.list(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a member")
    @ApiResponse(responseCode = "200", description = "Member updated")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Member not found")
    @ApiResponse(responseCode = "409", description = "Another member already uses this email")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody MemberRequest request) {
        return memberService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a member who has never bought a card")
    @ApiResponse(responseCode = "204", description = "Member deleted")
    @ApiResponse(responseCode = "404", description = "Member not found")
    @ApiResponse(responseCode = "409", description = "The member has membership cards")
    public void delete(@PathVariable Long id) {
        memberService.delete(id);
    }

    @PostMapping("/{id}/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Buy a membership card",
            description = "The card starts today, gets all visits of the plan and is valid for the plan's number of days.")
    @ApiResponse(responseCode = "201", description = "Card bought")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Member or card plan not found")
    @ApiResponse(responseCode = "409", description = "The card plan is no longer sold")
    public MembershipCardResponse purchaseCard(@PathVariable Long id, @Valid @RequestBody CardPurchaseRequest request) {
        return cardService.purchase(id, request);
    }

    @GetMapping("/{id}/cards")
    @Operation(summary = "List the cards of a member, the latest expiring first")
    @ApiResponse(responseCode = "200", description = "Cards of the member")
    @ApiResponse(responseCode = "404", description = "Member not found")
    public List<MembershipCardResponse> listCards(@PathVariable Long id) {
        return cardService.listForMember(id);
    }

}
