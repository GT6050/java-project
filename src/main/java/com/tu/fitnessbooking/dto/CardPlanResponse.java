package com.tu.fitnessbooking.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CardPlanResponse(
        Long id,
        String name,
        Integer visits,
        Integer validityDays,
        BigDecimal price,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

}
