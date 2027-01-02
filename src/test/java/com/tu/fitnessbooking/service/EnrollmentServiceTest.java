package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.EnrollmentMapper;
import com.tu.fitnessbooking.model.CardPlan;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.EnrollmentStatus;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.model.MembershipCard;
import com.tu.fitnessbooking.model.TrainingSession;
import com.tu.fitnessbooking.model.WorkoutType;
import com.tu.fitnessbooking.repository.EnrollmentRepository;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;
import com.tu.fitnessbooking.repository.TrainingSessionRepository;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 5, 18, 0);
    private static final Pageable PAGE = PageRequest.of(0, 20);

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TrainingSessionRepository sessionRepository;

    @Mock
    private MembershipCardRepository cardRepository;

    private EnrollmentService enrollmentService;

    @BeforeEach
    void setUp() {
        enrollmentService = new EnrollmentService(enrollmentRepository, memberRepository, sessionRepository,
                cardRepository, Mappers.getMapper(EnrollmentMapper.class), new CancellationPolicy(2), Clock.systemDefaultZone());
    }

    @Test
    void getReturnsSessionAndCardDetails() {
        when(enrollmentRepository.findWithDetailsById(7L)).thenReturn(Optional.of(enrollment()));

        EnrollmentResponse response = enrollmentService.get(7L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(response.memberName()).isEqualTo("Ivan Petrov");
        assertThat(response.sessionId()).isEqualTo(3L);
        assertThat(response.sessionStartsAt()).isEqualTo(START);
        assertThat(response.workoutTypeName()).isEqualTo("Yoga");
        assertThat(response.gymName()).isEqualTo("Center");
        assertThat(response.membershipCardId()).isEqualTo(5L);
        assertThat(response.cardPlanName()).isEqualTo("Standard 8");
    }

    @Test
    void getThrowsWhenMissing() {
        when(enrollmentRepository.findWithDetailsById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listForMemberReturnsPage() {
        Page<Enrollment> page = new PageImpl<>(List.of(enrollment()), PAGE, 1);
        when(memberRepository.existsById(1L)).thenReturn(true);
        when(enrollmentRepository.findByMemberId(1L, PAGE)).thenReturn(page);

        Page<EnrollmentResponse> result = enrollmentService.listForMember(1L, PAGE);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).extracting(EnrollmentResponse::id).containsExactly(7L);
    }

    @Test
    void listForMemberRejectsUnknownMember() {
        when(memberRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> enrollmentService.listForMember(9L, PAGE))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listForSessionReturnsPage() {
        Page<Enrollment> page = new PageImpl<>(List.of(enrollment()), PAGE, 1);
        when(sessionRepository.existsById(3L)).thenReturn(true);
        when(enrollmentRepository.findByTrainingSessionId(3L, PAGE)).thenReturn(page);

        assertThat(enrollmentService.listForSession(3L, PAGE).getContent())
                .extracting(EnrollmentResponse::memberId).containsExactly(1L);
    }

    @Test
    void listForSessionRejectsUnknownSession() {
        when(sessionRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> enrollmentService.listForSession(9L, PAGE))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Enrollment enrollment() {
        Member member = new Member();
        member.setId(1L);
        member.setFirstName("Ivan");
        member.setLastName("Petrov");

        Gym gym = new Gym();
        gym.setName("Center");
        WorkoutType yoga = new WorkoutType();
        yoga.setName("Yoga");
        TrainingSession session = new TrainingSession();
        session.setId(3L);
        session.setGym(gym);
        session.setWorkoutType(yoga);
        session.setStartsAt(START);
        session.setEndsAt(START.plusHours(1));

        CardPlan cardPlan = new CardPlan();
        cardPlan.setName("Standard 8");
        MembershipCard card = new MembershipCard();
        card.setId(5L);
        card.setCardPlan(cardPlan);

        Enrollment enrollment = new Enrollment();
        enrollment.setId(7L);
        enrollment.setMember(member);
        enrollment.setTrainingSession(session);
        enrollment.setMembershipCard(card);
        return enrollment;
    }

}
