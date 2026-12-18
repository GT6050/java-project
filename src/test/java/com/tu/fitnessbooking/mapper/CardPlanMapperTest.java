package com.tu.fitnessbooking.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.tu.fitnessbooking.dto.CardPlanRequest;
import com.tu.fitnessbooking.dto.CardPlanResponse;
import com.tu.fitnessbooking.model.CardPlan;

class CardPlanMapperTest {

    private final CardPlanMapper mapper = Mappers.getMapper(CardPlanMapper.class);

    @Test
    void mapsRequestToActivePlanAndBackToResponse() {
        CardPlan cardPlan = mapper.toEntity(new CardPlanRequest("Active 12", 12, 30, new BigDecimal("84.00")));
        cardPlan.setId(3L);

        CardPlanResponse response = mapper.toResponse(cardPlan);

        assertThat(response.id()).isEqualTo(3L);
        assertThat(response.name()).isEqualTo("Active 12");
        assertThat(response.visits()).isEqualTo(12);
        assertThat(response.validityDays()).isEqualTo(30);
        assertThat(response.price()).isEqualByComparingTo("84.00");
        assertThat(response.active()).isTrue();
    }

    @Test
    void updateKeepsIdAndInactiveStatus() {
        CardPlan cardPlan = new CardPlan();
        cardPlan.setId(3L);
        cardPlan.setActive(false);

        mapper.updateEntity(new CardPlanRequest("Active 12", 12, 45, new BigDecimal("90.00")), cardPlan);

        assertThat(cardPlan.getId()).isEqualTo(3L);
        assertThat(cardPlan.isActive()).isFalse();
        assertThat(cardPlan.getValidityDays()).isEqualTo(45);
    }

}
