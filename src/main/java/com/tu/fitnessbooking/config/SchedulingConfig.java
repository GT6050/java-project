package com.tu.fitnessbooking.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Tests turn the jobs off with fitness.jobs.enabled=false and call them directly
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "fitness.jobs.enabled", havingValue = "true")
public class SchedulingConfig {

}
