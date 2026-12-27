package com.tu.fitnessbooking.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.fitnessbooking.dto.MemberRequest;
import com.tu.fitnessbooking.dto.MemberResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.mapper.MemberMapper;
import com.tu.fitnessbooking.model.Member;
import com.tu.fitnessbooking.repository.MemberRepository;
import com.tu.fitnessbooking.repository.MembershipCardRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final MembershipCardRepository cardRepository;
    private final MemberMapper memberMapper;

    @Transactional
    public MemberResponse create(MemberRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw duplicateEmail(request.email());
        }
        return memberMapper.toResponse(memberRepository.save(memberMapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public MemberResponse get(Long id) {
        return memberMapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public Page<MemberResponse> list(Pageable pageable) {
        return memberRepository.findAll(pageable).map(memberMapper::toResponse);
    }

    @Transactional
    public MemberResponse update(Long id, MemberRequest request) {
        Member member = find(id);
        if (memberRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw duplicateEmail(request.email());
        }
        memberMapper.updateEntity(request, member);
        return memberMapper.toResponse(memberRepository.saveAndFlush(member));
    }

    @Transactional
    public void delete(Long id) {
        Member member = find(id);
        if (cardRepository.existsByMemberId(id)) {
            throw new ConflictException("Member " + id + " has membership cards");
        }
        memberRepository.delete(member);
    }

    private Member find(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member " + id + " not found"));
    }

    private ConflictException duplicateEmail(String email) {
        return new ConflictException("Member with email '" + email + "' already exists");
    }

}
