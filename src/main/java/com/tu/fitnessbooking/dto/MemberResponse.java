package com.tu.fitnessbooking.dto;

import java.time.Instant;

public record MemberResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        Instant createdAt,
        Instant updatedAt) {

}
