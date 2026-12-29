package com.tu.fitnessbooking.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.config.JpaAuditingConfig;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class MembershipCardRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 4);

    @Autowired
    private MembershipCardRepository cardRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Member member;
    private CardPlan cardPlan;

    @BeforeEach
    void setUp() {
        member = new Member();
        member.setFirstName("Ivan");
        member.setLastName("Petrov");
        member.setEmail("ivan.petrov@example.com");
        entityManager.persist(member);

        cardPlan = new CardPlan();
        cardPlan.setName("Standard 8");
        cardPlan.setVisits(8);
        cardPlan.setValidityDays(30);
        cardPlan.setPrice(new BigDecimal("64.00"));
        entityManager.persist(cardPlan);
    }

    @Test
    void savesActiveCardWithRelations() {
        MembershipCard saved = cardRepository.saveAndFlush(card(8, TODAY, TODAY.plusDays(30)));
        entityManager.clear();

        MembershipCard found = cardRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(found.getVersion()).isZero();
        assertThat(found.getMember().getEmail()).isEqualTo("ivan.petrov@example.com");
        assertThat(found.getCardPlan().getName()).isEqualTo("Standard 8");
        assertThat(found.getValidUntil()).isEqualTo(TODAY.plusDays(30));
    }

    @Test
    void acceptsCardWithoutRemainingVisits() {
        MembershipCard saved = cardRepository.saveAndFlush(card(0, TODAY, TODAY));

        assertThat(saved.getRemainingVisits()).isZero();
    }

    @Test
    void rejectsNegativeRemainingVisits() {
        MembershipCard invalid = card(-1, TODAY, TODAY.plusDays(30));

        assertThatThrownBy(() -> cardRepository.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsValidUntilBeforeValidFrom() {
        MembershipCard invalid = card(8, TODAY, TODAY.minusDays(1));

        assertThatThrownBy(() -> cardRepository.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsUsableCardsExpiringFirst() {
        MembershipCard later = cardRepository.save(card(8, TODAY.minusDays(5), TODAY.plusDays(40)));
        MembershipCard sooner = cardRepository.save(card(2, TODAY.minusDays(20), TODAY.plusDays(3)));
        cardRepository.save(card(0, TODAY.minusDays(5), TODAY.plusDays(30)));
        cardRepository.save(card(5, TODAY.minusDays(40), TODAY.minusDays(1)));
        cardRepository.save(card(5, TODAY.plusDays(1), TODAY.plusDays(31)));
        MembershipCard usedUp = card(4, TODAY.minusDays(5), TODAY.plusDays(25));
        usedUp.setStatus(CardStatus.USED_UP);
        cardRepository.save(usedUp);
        cardRepository.flush();

        assertThat(cardRepository.findUsableCardIds(member.getId(), TODAY))
                .containsExactly(sooner.getId(), later.getId());
        assertThat(cardRepository.findUsableCardIds(member.getId() + 100, TODAY)).isEmpty();
    }

    @Test
    void cardExpiringOnTheSessionDayIsStillUsable() {
        MembershipCard card = cardRepository.saveAndFlush(card(3, TODAY.minusDays(29), TODAY));

        assertThat(cardRepository.findUsableCardIds(member.getId(), TODAY)).containsExactly(card.getId());
        assertThat(cardRepository.findUsableCardIds(member.getId(), TODAY.plusDays(1))).isEmpty();
    }

    @Test
    void findByIdForUpdateLoadsTheCard() {
        MembershipCard saved = cardRepository.saveAndFlush(card(8, TODAY, TODAY.plusDays(30)));
        entityManager.clear();

        assertThat(cardRepository.findByIdForUpdate(saved.getId())).get()
                .extracting(MembershipCard::getRemainingVisits).isEqualTo(8);
    }

    @Test
    void findsActiveCardsThatExpiredBeforeToday() {
        MembershipCard expired = cardRepository.save(card(3, TODAY.minusDays(31), TODAY.minusDays(1)));
        cardRepository.save(card(3, TODAY.minusDays(30), TODAY));
        MembershipCard usedUp = card(0, TODAY.minusDays(40), TODAY.minusDays(10));
        usedUp.setStatus(CardStatus.USED_UP);
        cardRepository.save(usedUp);
        cardRepository.flush();

        assertThat(cardRepository.findExpiredActiveCardIds(TODAY)).containsExactly(expired.getId());
    }

    private MembershipCard card(int remainingVisits, LocalDate validFrom, LocalDate validUntil) {
        MembershipCard card = new MembershipCard();
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(remainingVisits);
        card.setValidFrom(validFrom);
        card.setValidUntil(validUntil);
        card.setPricePaid(new BigDecimal("64.00"));
        return card;
    }

}
