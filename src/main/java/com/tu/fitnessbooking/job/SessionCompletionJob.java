package com.tu.fitnessbooking.job;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.service.EnrollmentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@ConditionalOnProperty(name = "fitness.jobs.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class SessionCompletionJob {

    private final EnrollmentRepository enrollmentRepository;
    private final EnrollmentService enrollmentService;
    private final Clock clock;

    // Every session runs in its own transaction, so one failure does not stop the others
    @Scheduled(cron = "0 */5 * * * *")
    public int completeEndedSessions() {
        List<Long> sessionIds = enrollmentRepository.findEndedScheduledSessionIds(LocalDateTime.now(clock));
        int completed = 0;
        for (Long sessionId : sessionIds) {
            try {
                if (enrollmentService.completeSession(sessionId)) {
                    completed++;
                }
            } catch (RuntimeException ex) {
                log.error("Could not complete training session {}", sessionId, ex);
            }
        }
        if (completed > 0) {
            log.info("Completed {} training sessions", completed);
        }
        return completed;
    }

}
