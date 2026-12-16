package com.tu.fitnessbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.Member;

public interface MemberRepository extends JpaRepository<Member, Long> {

}
