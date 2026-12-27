package com.tu.fitnessbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.Enrollment;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

}
