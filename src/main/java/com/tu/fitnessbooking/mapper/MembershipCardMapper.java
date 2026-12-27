package com.tu.fitnessbooking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.tu.fitnessbooking.dto.MembershipCardResponse;
import com.tu.fitnessbooking.model.MembershipCard;

@Mapper
public interface MembershipCardMapper {

    @Mapping(target = "memberId", source = "member.id")
    @Mapping(target = "cardPlanId", source = "cardPlan.id")
    @Mapping(target = "cardPlanName", source = "cardPlan.name")
    MembershipCardResponse toResponse(MembershipCard card);

}
