package com.tu.fitnessbooking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.tu.fitnessbooking.dto.EnrollmentResponse;
import com.tu.fitnessbooking.model.Enrollment;
import com.tu.fitnessbooking.model.Member;

@Mapper
public interface EnrollmentMapper {

    @Mapping(target = "memberId", source = "member.id")
    @Mapping(target = "memberName", source = "member")
    @Mapping(target = "sessionId", source = "trainingSession.id")
    @Mapping(target = "sessionStartsAt", source = "trainingSession.startsAt")
    @Mapping(target = "sessionEndsAt", source = "trainingSession.endsAt")
    @Mapping(target = "workoutTypeName", source = "trainingSession.workoutType.name")
    @Mapping(target = "gymName", source = "trainingSession.gym.name")
    @Mapping(target = "membershipCardId", source = "membershipCard.id")
    @Mapping(target = "cardPlanName", source = "membershipCard.cardPlan.name")
    EnrollmentResponse toResponse(Enrollment enrollment);

    default String fullName(Member member) {
        return member.getFirstName() + " " + member.getLastName();
    }

}
