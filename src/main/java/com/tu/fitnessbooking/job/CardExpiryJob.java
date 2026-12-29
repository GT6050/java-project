package com.tu.fitnessbooking.job;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.service.MembershipCardService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@ConditionalOnProperty(name = "fitness.jobs.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class CardExpiryJob {

    private final MembershipCardRepository cardRepository;
    private final MembershipCardService cardService;
    private final Clock clock;

    @Scheduled(cron = "0 5 0 * * *")
    public int expireCards() {
        List<Long> cardIds = cardRepository.findExpiredActiveCardIds(LocalDate.now(clock));
        int expired = 0;
        for (Long cardId : cardIds) {
            try {
                if (cardService.expireCard(cardId)) {
                    expired++;
                }
            } catch (RuntimeException ex) {
                log.error("Could not expire membership card {}", cardId, ex);
            }
        }
        if (expired > 0) {
            log.info("Expired {} membership cards", expired);
        }
        return expired;
    }

}
