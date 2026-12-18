package com.tu.fitnessbooking.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CardPlanRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Positive Integer visits,
        @NotNull @Positive Integer validityDays,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal price) {

}
