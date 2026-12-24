package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.fitnessbooking.dto.CardPurchaseRequest;
import com.tu.fitnessbooking.dto.MembershipCardResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.MembershipCardMapper;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;

@ExtendWith(MockitoExtension.class)
class MembershipCardServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-04T08:00:00Z"), ZONE);
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 4);

    @Mock
    private MembershipCardRepository cardRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private CardPlanRepository cardPlanRepository;

    private MembershipCardService cardService;

    @BeforeEach
    void setUp() {
        cardService = new MembershipCardService(cardRepository, memberRepository, cardPlanRepository,
                Mappers.getMapper(MembershipCardMapper.class), CLOCK);
    }

    @Test
    void purchaseCreatesActiveCardFromPlan() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member()));
        when(cardPlanRepository.findById(2L)).thenReturn(Optional.of(cardPlan(true)));
        when(cardRepository.save(any(MembershipCard.class))).thenAnswer(invocation -> {
            MembershipCard card = invocation.getArgument(0);
            card.setId(5L);
            return card;
        });

        MembershipCardResponse response = cardService.purchase(1L, new CardPurchaseRequest(2L));

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.memberId()).isEqualTo(1L);
        assertThat(response.cardPlanName()).isEqualTo("Standard 8");
        assertThat(response.status()).isEqualTo(CardStatus.ACTIVE);
        assertThat(response.remainingVisits()).isEqualTo(8);
        assertThat(response.validFrom()).isEqualTo(TODAY);
        assertThat(response.validUntil()).isEqualTo(TODAY.plusDays(30));
        assertThat(response.pricePaid()).isEqualByComparingTo("64.00");
    }

    @Test
    void purchaseRejectsInactivePlan() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member()));
        when(cardPlanRepository.findById(2L)).thenReturn(Optional.of(cardPlan(false)));

        assertThatThrownBy(() -> cardService.purchase(1L, new CardPurchaseRequest(2L)))
                .isInstanceOf(ConflictException.class);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void purchaseRejectsUnknownMember() {
        when(memberRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.purchase(9L, new CardPurchaseRequest(2L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void purchaseRejectsUnknownPlan() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member()));
        when(cardPlanRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.purchase(1L, new CardPurchaseRequest(9L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listForMemberReturnsCards() {
        MembershipCard card = new MembershipCard();
        card.setId(5L);
        card.setMember(member());
        card.setCardPlan(cardPlan(true));
        when(memberRepository.existsById(1L)).thenReturn(true);
        when(cardRepository.findByMemberIdOrderByValidUntilDesc(1L)).thenReturn(List.of(card));

        assertThat(cardService.listForMember(1L)).extracting(MembershipCardResponse::id).containsExactly(5L);
    }

    @Test
    void listForMemberRejectsUnknownMember() {
        when(memberRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> cardService.listForMember(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    private Member member() {
        Member member = new Member();
        member.setId(1L);
        member.setFirstName("Ivan");
        member.setLastName("Petrov");
        member.setEmail("ivan.petrov@example.com");
        return member;
    }

    private CardPlan cardPlan(boolean active) {
        CardPlan cardPlan = new CardPlan();
        cardPlan.setId(2L);
        cardPlan.setName("Standard 8");
        cardPlan.setVisits(8);
        cardPlan.setValidityDays(30);
        cardPlan.setPrice(new BigDecimal("64.00"));
        cardPlan.setActive(active);
        return cardPlan;
    }

}
