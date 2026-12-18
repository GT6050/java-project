package com.tu.fitnessbooking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.fitnessbooking.model.Trainer;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {

}
