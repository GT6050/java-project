package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;

import com.tu.fitnessbooking.dto.TopTrainerResponse;
import com.tu.fitnessbooking.exception.BadRequestException;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final LocalDate DAY = LocalDate.of(2027, 1, 5);

    @Mock
    private TrainingSessionRepository sessionRepository;

    @InjectMocks
    private ReportService reportService;

    @Test
    void includesTheLastDay() {
        TopTrainerResponse row = new TopTrainerResponse(2L, "Ivan Petrov", 2, 6, 30.0);
        when(sessionRepository.findTopTrainers(DAY.atStartOfDay(), DAY.plusDays(1).atStartOfDay(), Limit.of(5)))
                .thenReturn(List.of(row));

        assertThat(reportService.topTrainers(DAY, DAY, 5)).containsExactly(row);
    }

    @Test
    void rejectsReversedPeriod() {
        assertThatThrownBy(() -> reportService.topTrainers(DAY, DAY.minusDays(1), 5))
                .isInstanceOf(BadRequestException.class);
    }

}
