package com.tu.fitnessbooking.seeder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.repository.CardPlanRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Profile("dev")
@Order(100)
@RequiredArgsConstructor
@Slf4j
public class MemberDataSeeder implements ApplicationRunner {

    private static final String[][] MEMBERS = {
            { "Ivan", "Petrov", "+359888000101" },
            { "Maria", "Georgieva", "+359888000102" },
            { "Stefan", "Dimitrov", "+359888000103" },
            { "Ralitsa", "Todorova", "+359888000104" },
            { "Hristo", "Marinov", "+359888000105" },
            { "Yana", "Vasileva", "+359888000106" },
            { "Boris", "Yordanov", "+359888000107" },
            { "Teodora", "Nikolova", "+359888000108" },
            { "Kaloyan", "Atanasov", "+359888000109" },
            { "Gergana", "Popova", "+359888000110" },
            { "Plamen", "Rusev", "+359888000111" },
            { "Simona", "Koleva", "+359888000112" } };

    private final CardPlanRepository cardPlanRepository;
    private final MemberRepository memberRepository;
    private final MembershipCardRepository cardRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (cardPlanRepository.count() > 0 || memberRepository.count() > 0) {
            log.info("Members and card plans already exist, skipping demo data");
            return;
        }

        CardPlan single = cardPlan("Single visit", 1, 7, "12.00");
        CardPlan standard = cardPlan("Standard 8", 8, 30, "64.00");
        CardPlan active = cardPlan("Active 12", 12, 30, "84.00");
        CardPlan pro = cardPlan("Pro 20", 20, 60, "130.00");

        List<Member> members = memberRepository.saveAll(Arrays.stream(MEMBERS)
                .map(data -> member(data[0], data[1], data[2]))
                .toList());

        LocalDate today = LocalDate.now(clock);
        cardRepository.saveAll(List.of(
                card(members.get(0), pro, today.minusDays(3), 18),
                card(members.get(1), active, today.minusDays(10), 9),
                card(members.get(2), standard, today.minusDays(5), 7),
                card(members.get(3), pro, today.minusDays(20), 12),
                card(members.get(4), active, today.minusDays(2), 12),
                card(members.get(5), standard, today.minusDays(1), 8),
                card(members.get(6), pro, today, 20),
                card(members.get(7), single, today, 1),
                // The last visit of this card is used in the demo of two enrollments at the same time
                card(members.get(8), active, today.minusDays(12), 1),
                // This card expires in two days
                card(members.get(9), standard, today.minusDays(28), 3)));

        log.info("Added {} card plans, {} members and {} membership cards", cardPlanRepository.count(),
                members.size(), cardRepository.count());
    }

    private CardPlan cardPlan(String name, int visits, int validityDays, String price) {
        CardPlan cardPlan = new CardPlan();
        cardPlan.setName(name);
        cardPlan.setVisits(visits);
        cardPlan.setValidityDays(validityDays);
        cardPlan.setPrice(new BigDecimal(price));
        return cardPlanRepository.save(cardPlan);
    }

    private Member member(String firstName, String lastName, String phone) {
        Member member = new Member();
        member.setFirstName(firstName);
        member.setLastName(lastName);
        member.setEmail((firstName + "." + lastName + "@example.com").toLowerCase());
        member.setPhone(phone);
        return member;
    }

    private MembershipCard card(Member member, CardPlan cardPlan, LocalDate boughtOn, int remainingVisits) {
        MembershipCard card = new MembershipCard();
        card.setMember(member);
        card.setCardPlan(cardPlan);
        card.setRemainingVisits(remainingVisits);
        card.setValidFrom(boughtOn);
        card.setValidUntil(boughtOn.plusDays(cardPlan.getValidityDays()));
        card.setPricePaid(cardPlan.getPrice());
        return card;
    }

}
