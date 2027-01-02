package com.tu.fitnessbooking.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MembershipCardService {

    private final MembershipCardRepository cardRepository;
    private final MemberRepository memberRepository;
    private final CardPlanRepository cardPlanRepository;
    private final MembershipCardMapper cardMapper;
    private final Clock clock;

    @Transactional
    public MembershipCardResponse purchase(Long memberId, CardPurchaseRequest request) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> memberNotFound(memberId));
        CardPlan cardPlan = cardPlanRepository.findById(request.cardPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Card plan " + request.cardPlanId() + " not found"));
        if (!cardPlan.isActive()) {
            throw new ConflictException("Card plan " + cardPlan.getId() + " is no longer sold");
        }

        LocalDate today = LocalDate.now(clock);
        MembershipCard card = new MembershipCard();
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(cardPlan.getVisits());
        card.setValidFrom(today);
        card.setValidUntil(today.plusDays(cardPlan.getValidityDays()));
        card.setPricePaid(cardPlan.getPrice());
        return cardMapper.toResponse(cardRepository.save(card));
    }

    /** @return true if the card was expired by this call */
    @Transactional
    public boolean expireCard(Long cardId) {
        MembershipCard card = cardRepository.findByIdForUpdate(cardId).orElse(null);
        if (card == null || card.getStatus() != CardStatus.ACTIVE
                || !card.getValidUntil().isBefore(LocalDate.now(clock))) {
            return false;
        }
        card.setStatus(CardStatus.EXPIRED);
        return true;
    }

    @Transactional(readOnly = true)
    public List<MembershipCardResponse> listForMember(Long memberId) {
        if (!memberRepository.existsById(memberId)) {
            throw memberNotFound(memberId);
        }
        return cardRepository.findByMemberIdOrderByValidUntilDesc(memberId).stream()
                .map(cardMapper::toResponse)
                .toList();
    }

    private ResourceNotFoundException memberNotFound(Long memberId) {
        return new ResourceNotFoundException("Member " + memberId + " not found");
    }

}
