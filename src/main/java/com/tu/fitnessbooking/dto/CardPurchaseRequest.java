package com.tu.fitnessbooking.dto;

import jakarta.validation.constraints.NotNull;

public record CardPurchaseRequest(@NotNull Long cardPlanId) {

}
