package com.tu.fitnessbooking.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tu.fitnessbooking.dto.TopTrainerResponse;
import com.tu.fitnessbooking.service.ReportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Statistics about completed training sessions")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/top-trainers")
    @Operation(summary = "Trainers with the most attended members",
            description = "Counts completed sessions in the period, both days included. Occupancy is the share of "
                    + "all spots in those sessions that were taken by members who checked in.")
    @ApiResponse(responseCode = "200", description = "Trainers with completed sessions, most attended first")
    @ApiResponse(responseCode = "400", description = "Missing or invalid parameter, or the period ends before it starts")
    public List<TopTrainerResponse> topTrainers(@RequestParam LocalDate from, @RequestParam LocalDate to,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return reportService.topTrainers(from, to, limit);
    }

}
