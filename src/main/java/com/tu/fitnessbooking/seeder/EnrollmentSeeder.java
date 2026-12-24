package com.tu.fitnessbooking.seeder;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.SessionStatus;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enrolls the first seeded members in the upcoming sessions. Runs after the seeders of
 * sessions and members, and does nothing while there are no upcoming sessions.
 */
@Component
@Profile("dev")
@Order(110)
@RequiredArgsConstructor
@Slf4j
public class EnrollmentSeeder implements ApplicationRunner {

    private static final int ENROLLED_MEMBERS = 6;
    private static final int SESSIONS_PER_MEMBER = 2;

    private final EnrollmentRepository enrollmentRepository;
    private final MembershipCardRepository cardRepository;
    private final TrainingSessionRepository sessionRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (enrollmentRepository.count() > 0) {
            log.info("Enrollments already exist, skipping demo data");
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<TrainingSession> sessions = sessionRepository.findAll(Sort.by("startsAt")).stream()
                .filter(session -> session.getStatus() == SessionStatus.SCHEDULED)
                .filter(session -> session.getStartsAt().isAfter(now))
                .filter(session -> session.getCapacity() > 2)
                .toList();
        if (sessions.isEmpty()) {
            log.info("No upcoming training sessions, skipping demo enrollments");
            return;
        }

        List<MembershipCard> cards = cardRepository.findAll(Sort.by("id")).stream()
                .filter(card -> card.getStatus() == CardStatus.ACTIVE && card.getRemainingVisits() > SESSIONS_PER_MEMBER)
                .limit(ENROLLED_MEMBERS)
                .toList();

        int created = 0;
        for (int i = 0; i < cards.size(); i++) {
            MembershipCard card = cards.get(i);
            for (int j = 0; j < SESSIONS_PER_MEMBER && j < sessions.size(); j++) {
                TrainingSession session = sessions.get((i + j) % sessions.size());
                if (canEnroll(card, session)) {
                    enroll(card, session);
                    created++;
                }
            }
        }
        log.info("Added {} demo enrollments", created);
    }

    private boolean canEnroll(MembershipCard card, TrainingSession session) {
        return session.getAvailableSpots() > 0
                && card.getRemainingVisits() > 0
                && !card.getValidUntil().isBefore(session.getStartsAt().toLocalDate())
                && !card.getValidFrom().isAfter(session.getStartsAt().toLocalDate());
    }

    private void enroll(MembershipCard card, TrainingSession session) {
        session.setAvailableSpots(session.getAvailableSpots() - 1);
        card.setRemainingVisits(card.getRemainingVisits() - 1);
        if (card.getRemainingVisits() == 0) {
            card.setStatus(CardStatus.USED_UP);
        }
        Enrollment enrollment = new Enrollment();
        enrollment.setMember(card.getMember());
        enrollment.setTrainingSession(session);
        enrollment.setMembershipCard(card);
        enrollmentRepository.save(enrollment);
    }

}
