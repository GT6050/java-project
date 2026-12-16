package com.tu.fitnessbooking.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.tu.fitnessbooking.dto.MemberRequest;
import com.tu.fitnessbooking.dto.MemberResponse;
import com.tu.fitnessbooking.model.Member;

class MemberMapperTest {

    private final MemberMapper mapper = Mappers.getMapper(MemberMapper.class);

    @Test
    void mapsRequestToEntityAndBackToResponse() {
        Member member = mapper.toEntity(
                new MemberRequest("Maria", "Georgieva", "maria.georgieva@example.com", "+359888000102"));
        member.setId(5L);

        MemberResponse response = mapper.toResponse(member);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.firstName()).isEqualTo("Maria");
        assertThat(response.lastName()).isEqualTo("Georgieva");
        assertThat(response.email()).isEqualTo("maria.georgieva@example.com");
        assertThat(response.phone()).isEqualTo("+359888000102");
    }

    @Test
    void updateKeepsId() {
        Member member = new Member();
        member.setId(5L);
        member.setFirstName("Maria");

        mapper.updateEntity(new MemberRequest("Mariya", "Georgieva", "maria.georgieva@example.com", null), member);

        assertThat(member.getId()).isEqualTo(5L);
        assertThat(member.getFirstName()).isEqualTo("Mariya");
    }

}
