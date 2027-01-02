package com.tu.fitnessbooking.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.TopTrainerResponse;
import com.tu.fitnessbooking.exception.BadRequestException;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final TrainingSessionRepository sessionRepository;

    // The last day of the period is included
    @Transactional(readOnly = true)
    public List<TopTrainerResponse> topTrainers(LocalDate from, LocalDate to, int limit) {
        if (to.isBefore(from)) {
            throw new BadRequestException("The end of the period is before its start");
        }
        return sessionRepository.findTopTrainers(from.atStartOfDay(), to.plusDays(1).atStartOfDay(),
                Limit.of(limit));
    }

}
