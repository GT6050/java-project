package com.tu.fitnessbooking.dto;

import jakarta.validation.constraints.NotNull;

public record EnrollmentRequest(@NotNull Long memberId, @NotNull Long sessionId) {

}
