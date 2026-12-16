package com.tu.fitnessbooking.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.tu.fitnessbooking.config.JpaAuditingConfig;
import com.tu.fitnessbooking.model.CardPlan;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class CardPlanRepositoryTest {

    @Autowired
    private CardPlanRepository cardPlanRepository;

    @Test
    void savesActivePlanByDefault() {
        CardPlan saved = cardPlanRepository.saveAndFlush(cardPlan("Standard 8", 8, 30, "64.00"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.isActive()).isTrue();
    }

    @Test
    void acceptsFreePlan() {
        CardPlan saved = cardPlanRepository.saveAndFlush(cardPlan("Trial visit", 1, 7, "0.00"));

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void rejectsDuplicateName() {
        cardPlanRepository.saveAndFlush(cardPlan("Standard 8", 8, 30, "64.00"));
        CardPlan duplicate = cardPlan("Standard 8", 12, 30, "84.00");

        assertThatThrownBy(() -> cardPlanRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @CsvSource({ "0, 30, 64.00", "8, 0, 64.00", "8, 30, -0.01" })
    void rejectsValuesOutsideTheChecks(int visits, int validityDays, String price) {
        CardPlan invalid = cardPlan("Standard 8", visits, validityDays, price);

        assertThatThrownBy(() -> cardPlanRepository.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private CardPlan cardPlan(String name, int visits, int validityDays, String price) {
        CardPlan cardPlan = new CardPlan();
        cardPlan.setName(name);
        cardPlan.setVisits(visits);
        cardPlan.setValidityDays(validityDays);
        cardPlan.setPrice(new BigDecimal(price));
        return cardPlan;
    }

}
