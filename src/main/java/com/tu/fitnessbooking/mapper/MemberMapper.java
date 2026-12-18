package com.tu.fitnessbooking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.tu.fitnessbooking.dto.MemberRequest;
import com.tu.fitnessbooking.dto.MemberResponse;
import com.tu.fitnessbooking.model.Member;

@Mapper
public interface MemberMapper {

    @Mapping(target = "id", ignore = true)
    Member toEntity(MemberRequest request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(MemberRequest request, @MappingTarget Member member);

    MemberResponse toResponse(Member member);

}
