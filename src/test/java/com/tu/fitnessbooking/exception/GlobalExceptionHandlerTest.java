package com.tu.fitnessbooking.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;

import org.hibernate.query.sqm.UnknownPathException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.fitnessbooking.controller.GymController;
import com.tu.fitnessbooking.model.Gym;
import com.tu.fitnessbooking.service.GymService;

@WebMvcTest(GymController.class)
@ActiveProfiles("test")
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GymService gymService;

    static Stream<Arguments> serviceErrors() {
        return Stream.of(
                Arguments.of(new ResourceNotFoundException("Gym 1 not found"), 404, "Gym 1 not found"),
                Arguments.of(new ConflictException("Gym 1 has training sessions"), 409, "Gym 1 has training sessions"),
                Arguments.of(new BadRequestException("Bad period"), 400, "Bad period"),
                Arguments.of(new ObjectOptimisticLockingFailureException(Gym.class, 1L), 409,
                        "The record was changed by another request, try again"),
                Arguments.of(new DataIntegrityViolationException("uk_secret"), 409,
                        "The request conflicts with existing data"),
                Arguments.of(new InvalidDataAccessApiUsageException("secret",
                        new IllegalArgumentException(new UnknownPathException("secret"))), 400, "Unknown sort property"),
                Arguments.of(new InvalidDataAccessApiUsageException("secret"), 500, "Unexpected error"),
                Arguments.of(new IllegalStateException("secret"), 500, "Unexpected error"));
    }

    @ParameterizedTest
    @MethodSource("serviceErrors")
    void mapsServiceErrors(RuntimeException error, int status, String detail) throws Exception {
        when(gymService.get(1L)).thenThrow(error);

        mockMvc.perform(get("/api/gyms/1"))
                .andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(detail))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void reportsInvalidFields() throws Exception {
        mockMvc.perform(post("/api/gyms").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"address\":\"1 Vitosha Blvd\",\"city\":\"Sofia\",\"maxCapacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.maxCapacity").exists())
                .andExpect(jsonPath("$.errors.city").doesNotExist());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/gyms").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsWrongParameterType() throws Exception {
        mockMvc.perform(get("/api/gyms/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void keepsSpringStatusCodes() throws Exception {
        mockMvc.perform(get("/api/unknown")).andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/gyms")).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post("/api/gyms").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

}
