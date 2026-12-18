package com.tu.fitnessbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.WorkoutType;

public interface WorkoutTypeRepository extends JpaRepository<WorkoutType, Long> {

}
