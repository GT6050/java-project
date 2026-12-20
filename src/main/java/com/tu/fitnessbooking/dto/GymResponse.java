package com.tu.fitnessbooking.dto;

import java.time.Instant;

public record GymResponse(
        Long id,
        String name,
        String address,
        String city,
        Integer maxCapacity,
        Instant createdAt,
        Instant updatedAt) {

}
