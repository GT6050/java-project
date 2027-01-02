package com.tu.fitnessbooking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.fitnessbooking.dto.CardPlanRequest;
import com.tu.fitnessbooking.dto.CardPlanResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.service.CardPlanService;

@WebMvcTest(CardPlanController.class)
@ActiveProfiles("test")
class CardPlanControllerTest {

    private static final String VALID = """
            {"name":"Standard 8","visits":8,"validityDays":30,"price":64.00}
            """;
    private static final CardPlanResponse STANDARD = new CardPlanResponse(2L, "Standard 8", 8, 30,
            new BigDecimal("64.00"), true, Instant.parse("2027-01-03T10:00:00Z"), Instant.parse("2027-01-03T10:00:00Z"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardPlanService cardPlanService;

    @Test
    void createReturns201WithThePlan() throws Exception {
        when(cardPlanService.create(any(CardPlanRequest.class))).thenReturn(STANDARD);

        mockMvc.perform(post("/api/card-plans").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void createWithInvalidFieldsReturns400WithEveryField() throws Exception {
        mockMvc.perform(post("/api/card-plans").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"visits\":0,\"validityDays\":30,\"price\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.visits").exists())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.validityDays").doesNotExist());
        verifyNoInteractions(cardPlanService);
    }

    @Test
    void createWithTakenNameReturns409() throws Exception {
        when(cardPlanService.create(any(CardPlanRequest.class)))
                .thenThrow(new ConflictException("Card plan 'Standard 8' already exists"));

        mockMvc.perform(post("/api/card-plans").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Card plan 'Standard 8' already exists"));
    }

    @Test
    void getReturnsThePlan() throws Exception {
        when(cardPlanService.get(2L)).thenReturn(STANDARD);

        mockMvc.perform(get("/api/card-plans/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visits").value(8));
    }

    @Test
    void getUnknownPlanReturns404() throws Exception {
        when(cardPlanService.get(9L)).thenThrow(new ResourceNotFoundException("Card plan 9 not found"));

        mockMvc.perform(get("/api/card-plans/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Card plan 9 not found"));
    }

    @Test
    void listReturnsAPage() throws Exception {
        when(cardPlanService.list(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(STANDARD), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/card-plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Standard 8"));
    }

    @Test
    void updateReturnsTheChangedPlan() throws Exception {
        when(cardPlanService.update(eq(2L), any(CardPlanRequest.class))).thenReturn(STANDARD);

        mockMvc.perform(put("/api/card-plans/2").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(64.00));
    }

    @Test
    void updateUnknownPlanReturns404() throws Exception {
        when(cardPlanService.update(eq(9L), any(CardPlanRequest.class)))
                .thenThrow(new ResourceNotFoundException("Card plan 9 not found"));

        mockMvc.perform(put("/api/card-plans/9").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/card-plans/2")).andExpect(status().isNoContent());

        verify(cardPlanService).delete(2L);
    }

}
