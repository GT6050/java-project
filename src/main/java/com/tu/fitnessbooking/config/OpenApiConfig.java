package com.tu.fitnessbooking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fitnessBookingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Fitness Booking API")
                .description("Gyms, trainers, group training sessions with limited spots, membership cards and enrollments")
                .version("1.0.0")
                .contact(new Contact().name("Georgi Todorov and Kiril Kraev")));
    }

}
