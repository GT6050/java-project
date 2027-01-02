package com.tu.fitnessbooking.dto;

public record TopTrainerResponse(
        Long trainerId,
        String trainerName,
        long completedSessions,
        long attendedCount,
        double occupancyPercent) {

    // Called by the report query
    public TopTrainerResponse(Long trainerId, String firstName, String lastName, long completedSessions,
            long attendedCount, long totalCapacity) {
        this(trainerId, firstName + " " + lastName, completedSessions, attendedCount,
                Math.round(1000.0 * attendedCount / totalCapacity) / 10.0);
    }

}
