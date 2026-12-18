package com.tu.fitnessbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.Gym;

public interface GymRepository extends JpaRepository<Gym, Long> {

}
