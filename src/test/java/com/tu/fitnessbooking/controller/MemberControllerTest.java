package com.tu.fitnessbooking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import java.time.LocalDate;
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

import com.tu.fitnessbooking.dto.CardPurchaseRequest;
import com.tu.fitnessbooking.dto.MemberRequest;
import com.tu.fitnessbooking.dto.MemberResponse;
import com.tu.fitnessbooking.dto.MembershipCardResponse;
import com.tu.fitnessbooking.exception.ConflictException;
import com.tu.fitnessbooking.exception.ResourceNotFoundException;
import com.tu.fitnessbooking.model.CardStatus;
import com.tu.fitnessbooking.service.MemberService;
import com.tu.fitnessbooking.service.MembershipCardService;

@WebMvcTest(MemberController.class)
@ActiveProfiles("test")
class MemberControllerTest {

    private static final String VALID = """
            {"firstName":"Ivan","lastName":"Petrov","email":"ivan.petrov@example.com","phone":"+359888123456"}
            """;
    private static final MemberResponse IVAN = new MemberResponse(1L, "Ivan", "Petrov", "ivan.petrov@example.com",
            "+359888123456", Instant.parse("2027-01-03T10:00:00Z"), Instant.parse("2027-01-03T10:00:00Z"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemberService memberService;

    @MockitoBean
    private MembershipCardService cardService;

    @Test
    void createReturns201WithTheMember() throws Exception {
        when(memberService.create(any(MemberRequest.class))).thenReturn(IVAN);

        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan.petrov@example.com"));
    }

    @Test
    void createWithInvalidFieldsReturns400WithEveryField() throws Exception {
        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Petrov\",\"email\":\"not-an-email\",\"phone\":\"12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phone").exists())
                .andExpect(jsonPath("$.errors.lastName").doesNotExist());
        verifyNoInteractions(memberService);
    }

    @Test
    void createWithTakenEmailReturns409() throws Exception {
        when(memberService.create(any(MemberRequest.class)))
                .thenThrow(new ConflictException("Member with email 'ivan.petrov@example.com' already exists"));

        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Member with email 'ivan.petrov@example.com' already exists"));
    }

    @Test
    void getReturnsTheMember() throws Exception {
        when(memberService.get(1L)).thenReturn(IVAN);

        mockMvc.perform(get("/api/members/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ivan"));
    }

    @Test
    void getUnknownMemberReturns404() throws Exception {
        when(memberService.get(9L)).thenThrow(new ResourceNotFoundException("Member 9 not found"));

        mockMvc.perform(get("/api/members/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Member 9 not found"));
    }

    @Test
    void listReturnsAPage() throws Exception {
        when(memberService.list(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(IVAN), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void updateReturnsTheChangedMember() throws Exception {
        when(memberService.update(eq(1L), any(MemberRequest.class))).thenReturn(IVAN);

        mockMvc.perform(put("/api/members/1").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Petrov"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/members/1")).andExpect(status().isNoContent());
    }

    @Test
    void deleteMemberWithCardsReturns409() throws Exception {
        doThrow(new ConflictException("Member 1 has membership cards")).when(memberService).delete(1L);

        mockMvc.perform(delete("/api/members/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Member 1 has membership cards"));
    }

    @Test
    void purchaseCardReturns201WithTheCard() throws Exception {
        when(cardService.purchase(eq(1L), any(CardPurchaseRequest.class))).thenReturn(card());

        mockMvc.perform(post("/api/members/1/cards").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardPlanId\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.remainingVisits").value(8))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.validUntil").value("2027-02-02"));
    }

    @Test
    void purchaseCardWithoutPlanReturns400() throws Exception {
        mockMvc.perform(post("/api/members/1/cards").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.cardPlanId").exists());
        verifyNoInteractions(cardService);
    }

    @Test
    void purchaseCardOfPlanNoLongerSoldReturns409() throws Exception {
        when(cardService.purchase(eq(1L), any(CardPurchaseRequest.class)))
                .thenThrow(new ConflictException("Card plan 2 is no longer sold"));

        mockMvc.perform(post("/api/members/1/cards").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardPlanId\":2}"))
                .andExpect(status().isConflict());
    }

    @Test
    void purchaseCardForUnknownMemberReturns404() throws Exception {
        when(cardService.purchase(eq(9L), any(CardPurchaseRequest.class)))
                .thenThrow(new ResourceNotFoundException("Member 9 not found"));

        mockMvc.perform(post("/api/members/9/cards").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardPlanId\":2}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listCardsReturnsTheCards() throws Exception {
        when(cardService.listForMember(1L)).thenReturn(List.of(card()));

        mockMvc.perform(get("/api/members/1/cards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cardPlanName").value("Standard 8"));
    }

    private MembershipCardResponse card() {
        return new MembershipCardResponse(5L, 1L, 2L, "Standard 8", 8, LocalDate.of(2027, 1, 3),
                LocalDate.of(2027, 2, 2), new BigDecimal("64.00"), CardStatus.ACTIVE, Instant.parse("2027-01-03T10:00:00Z"));
    }

}
