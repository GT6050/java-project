package com.tu.fitnessbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.fitnessbooking.dto.MemberRequest;
import com.tu.fitnessbooking.dto.MemberResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.MemberMapper;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    private static final MemberRequest REQUEST =
            new MemberRequest("Maria", "Georgieva", "maria.georgieva@example.com", "+359888000102");

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MembershipCardRepository cardRepository;

    private MemberService memberService;

    @BeforeEach
    void setUp() {
        memberService = new MemberService(memberRepository, cardRepository, Mappers.getMapper(MemberMapper.class));
    }

    @Test
    void createSavesMember() {
        when(memberRepository.existsByEmail(REQUEST.email())).thenReturn(false);
        when(memberRepository.save(any(Member.class))).thenAnswer(invocation -> {
            Member member = invocation.getArgument(0);
            member.setId(1L);
            return member;
        });

        MemberResponse response = memberService.create(REQUEST);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("maria.georgieva@example.com");
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(memberRepository.existsByEmail(REQUEST.email())).thenReturn(true);

        assertThatThrownBy(() -> memberService.create(REQUEST)).isInstanceOf(ConflictException.class);
        verify(memberRepository, never()).save(any());
    }

    @Test
    void updateChangesFields() {
        Member member = member(1L);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(memberRepository.existsByEmailAndIdNot(REQUEST.email(), 1L)).thenReturn(false);
        when(memberRepository.saveAndFlush(member)).thenReturn(member);

        MemberResponse response = memberService.update(1L, REQUEST);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.firstName()).isEqualTo("Maria");
        assertThat(response.phone()).isEqualTo("+359888000102");
    }

    @Test
    void updateRejectsEmailOfAnotherMember() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member(1L)));
        when(memberRepository.existsByEmailAndIdNot(REQUEST.email(), 1L)).thenReturn(true);

        assertThatThrownBy(() -> memberService.update(1L, REQUEST)).isInstanceOf(ConflictException.class);
        verify(memberRepository, never()).saveAndFlush(any());
    }

    @Test
    void getThrowsWhenMissing() {
        when(memberRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> memberService.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRejectsMemberWithCards() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member(1L)));
        when(cardRepository.existsByMemberId(1L)).thenReturn(true);

        assertThatThrownBy(() -> memberService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(memberRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesMemberWithoutCards() {
        Member member = member(1L);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));

        memberService.delete(1L);

        verify(memberRepository).delete(member);
    }

    private Member member(Long id) {
        Member member = new Member();
        member.setId(id);
        member.setFirstName("Mariya");
        member.setLastName("Georgieva");
        member.setEmail("old@example.com");
        return member;
    }

}
