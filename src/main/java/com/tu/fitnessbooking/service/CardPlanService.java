package com.tu.fitnessbooking.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.CardPlanRequest;
import com.tu.fitnessbooking.dto.CardPlanResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.CardPlanMapper;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CardPlanService {

    private final CardPlanRepository cardPlanRepository;
    private final MembershipCardRepository cardRepository;
    private final CardPlanMapper cardPlanMapper;

    @Transactional
    public CardPlanResponse create(CardPlanRequest request) {
        if (cardPlanRepository.existsByName(request.name())) {
            throw duplicateName(request.name());
        }
        return cardPlanMapper.toResponse(cardPlanRepository.save(cardPlanMapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public CardPlanResponse get(Long id) {
        return cardPlanMapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public Page<CardPlanResponse> list(Pageable pageable) {
        return cardPlanRepository.findAll(pageable).map(cardPlanMapper::toResponse);
    }

    @Transactional
    public CardPlanResponse update(Long id, CardPlanRequest request) {
        CardPlan cardPlan = find(id);
        if (cardPlanRepository.existsByNameAndIdNot(request.name(), id)) {
            throw duplicateName(request.name());
        }
        cardPlanMapper.updateEntity(request, cardPlan);
        return cardPlanMapper.toResponse(cardPlanRepository.saveAndFlush(cardPlan));
    }

    @Transactional
    public void delete(Long id) {
        CardPlan cardPlan = find(id);
        // A plan that was already sold stays for its cards and is only taken off sale
        if (cardRepository.existsByCardPlanId(id)) {
            cardPlan.setActive(false);
            return;
        }
        cardPlanRepository.delete(cardPlan);
    }

    private CardPlan find(Long id) {
        return cardPlanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card plan " + id + " not found"));
    }

    private ConflictException duplicateName(String name) {
        return new ConflictException("Card plan with name '" + name + "' already exists");
    }

}
