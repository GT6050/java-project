package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.fitnessbooking.dto.CardPlanRequest;
import com.tu.fitnessbooking.dto.CardPlanResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.CardPlanMapper;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;

@ExtendWith(MockitoExtension.class)
class CardPlanServiceTest {

    private static final CardPlanRequest REQUEST = new CardPlanRequest("Active 12", 12, 30, new BigDecimal("84.00"));

    @Mock
    private CardPlanRepository cardPlanRepository;

    @Mock
    private MembershipCardRepository cardRepository;

    private CardPlanService cardPlanService;

    @BeforeEach
    void setUp() {
        cardPlanService = new CardPlanService(cardPlanRepository, cardRepository,
                Mappers.getMapper(CardPlanMapper.class));
    }

    @Test
    void createSavesActivePlan() {
        when(cardPlanRepository.existsByName("Active 12")).thenReturn(false);
        when(cardPlanRepository.save(any(CardPlan.class))).thenAnswer(invocation -> {
            CardPlan cardPlan = invocation.getArgument(0);
            cardPlan.setId(1L);
            return cardPlan;
        });

        CardPlanResponse response = cardPlanService.create(REQUEST);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.active()).isTrue();
    }

    @Test
    void createRejectsDuplicateName() {
        when(cardPlanRepository.existsByName("Active 12")).thenReturn(true);

        assertThatThrownBy(() -> cardPlanService.create(REQUEST)).isInstanceOf(ConflictException.class);
        verify(cardPlanRepository, never()).save(any());
    }

    @Test
    void updateChangesFields() {
        CardPlan cardPlan = cardPlan(1L);
        when(cardPlanRepository.findById(1L)).thenReturn(Optional.of(cardPlan));
        when(cardPlanRepository.existsByNameAndIdNot("Active 12", 1L)).thenReturn(false);
        when(cardPlanRepository.saveAndFlush(cardPlan)).thenReturn(cardPlan);

        CardPlanResponse response = cardPlanService.update(1L, REQUEST);

        assertThat(response.visits()).isEqualTo(12);
        assertThat(response.price()).isEqualByComparingTo("84.00");
    }

    @Test
    void updateRejectsNameOfAnotherPlan() {
        when(cardPlanRepository.findById(1L)).thenReturn(Optional.of(cardPlan(1L)));
        when(cardPlanRepository.existsByNameAndIdNot("Active 12", 1L)).thenReturn(true);

        assertThatThrownBy(() -> cardPlanService.update(1L, REQUEST)).isInstanceOf(ConflictException.class);
    }

    @Test
    void getThrowsWhenMissing() {
        when(cardPlanRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardPlanService.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteDeactivatesPlanWithIssuedCards() {
        CardPlan cardPlan = cardPlan(1L);
        when(cardPlanRepository.findById(1L)).thenReturn(Optional.of(cardPlan));
        when(cardRepository.existsByCardPlanId(1L)).thenReturn(true);

        cardPlanService.delete(1L);

        assertThat(cardPlan.isActive()).isFalse();
        verify(cardPlanRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesPlanWithoutCards() {
        CardPlan cardPlan = cardPlan(1L);
        when(cardPlanRepository.findById(1L)).thenReturn(Optional.of(cardPlan));

        cardPlanService.delete(1L);

        verify(cardPlanRepository).delete(cardPlan);
    }

    private CardPlan cardPlan(Long id) {
        CardPlan cardPlan = new CardPlan();
        cardPlan.setId(id);
        cardPlan.setName("Standard 12");
        cardPlan.setVisits(10);
        cardPlan.setValidityDays(30);
        cardPlan.setPrice(new BigDecimal("80.00"));
        return cardPlan;
    }

}
