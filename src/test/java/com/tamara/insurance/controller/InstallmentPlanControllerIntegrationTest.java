package com.tamara.insurance.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tamara.insurance.dto.CreatePlanRequest;
import com.tamara.insurance.repository.PromoCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class InstallmentPlanControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PromoCodeRepository promoCodeRepository;

    private static int counter = 0;
    private LocalDate startDate;

    @BeforeEach
    void setUp() {
        startDate = LocalDate.now().plusDays(7);
        // DataSeeder has already seeded WELCOME10 (valid), RAMADAN25 (expired), NEWYEAR50 (not yet valid)
    }

    private String uniquePolicy() {
        return "POL-" + System.nanoTime() + "-" + (counter++);
    }

    private MvcResult createPlan(String policy, String category, String premium,
                                 int installments, LocalDate start, String promo) throws Exception {
        var body = objectMapper.writeValueAsString(
                new CreatePlanRequest(policy, category, new BigDecimal(premium), installments, start, promo));
        return mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
    }

    // --- Happy path ---

    @Test
    @DisplayName("POST /plans creates a valid 12-installment plan with exact total")
    void createPlan_happyPath() throws Exception {
        MvcResult result = createPlan(uniquePolicy(), "HEALTH", "1200.00", 12, startDate, null);

        String json = result.getResponse().getContentAsString();
        assertThat(json).contains("\"totalPayable\":1266.00");   // 1200 + 5.5% = 66
        assertThat(json).contains("\"processingFee\":66.00");
        assertThat(json).contains("\"installmentCount\":12");

        // schedule sums back to total exactly
        com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(json);
        java.math.BigDecimal sum = java.math.BigDecimal.ZERO;
        for (var inst : root.get("schedule")) {
            sum = sum.add(new java.math.BigDecimal(inst.get("amount").asText()));
        }
        assertThat(sum).isEqualByComparingTo(new java.math.BigDecimal("1266.00"));
    }

    @Test
    @DisplayName("High-risk category (AVIATION) enforces 30% minimum upfront")
    void createPlan_highRiskUpfront() throws Exception {
        MvcResult result = createPlan(uniquePolicy(), "AVIATION", "1000.00", 10, startDate, null);

        com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString());
        // total = 1000 + 10% = 1100; upfront = 30% = 330; installments cover 770
        assertThat(new java.math.BigDecimal(root.get("totalPayable").asText()))
                .isEqualByComparingTo("1100.00");
        assertThat(new java.math.BigDecimal(root.get("upfrontAmount").asText()))
                .isEqualByComparingTo("330.00");

        java.math.BigDecimal sum = java.math.BigDecimal.ZERO;
        for (var inst : root.get("schedule")) {
            sum = sum.add(new java.math.BigDecimal(inst.get("amount").asText()));
        }
        assertThat(sum).isEqualByComparingTo(new java.math.BigDecimal("770.00"));
    }

    @Test
    @DisplayName("Valid promo code reduces the processing fee")
    void createPlan_validPromoCode() throws Exception {
        String policy = uniquePolicy();
        // WELCOME10 = 10% off the processing fee
        MvcResult result = createPlan(policy, "AUTO", "1000.00", 5, startDate, "WELCOME10");
        com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString());

        assertThat(new java.math.BigDecimal(root.get("processingFee").asText()))
                .isEqualByComparingTo("58.50");   // 65 - 6.5
        assertThat(root.get("promoCode").asText()).isEqualTo("WELCOME10");
        assertThat(new java.math.BigDecimal(root.get("totalPayable").asText()))
                .isEqualByComparingTo("1058.50");
    }

    @Test
    @DisplayName("GET /plans/{id} returns the created plan")
    void getPlan_afterCreation() throws Exception {
        String policy = uniquePolicy();
        MvcResult created = createPlan(policy, "LIFE", "500.00", 4, startDate, null);
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/plans/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.policyNumber").value(policy))
                .andExpect(jsonPath("$.installmentCount").value(4))
                .andExpect(jsonPath("$.schedule.length()").value(4));
    }

    @Test
    @DisplayName("GET /plans/{id}/summary returns contract-style paragraph")
    void getSummary_afterCreation() throws Exception {
        String policy = uniquePolicy();
        MvcResult created = createPlan(policy, "TRAVEL", "800.00", 6, startDate, "WELCOME10");
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        MvcResult summary = mockMvc.perform(get("/api/v1/plans/{id}/summary", id))
                .andExpect(status().isOk())
                .andReturn();
        String text = objectMapper.readTree(summary.getResponse().getContentAsString())
                .get("summary").asText();
        assertThat(text).contains(policy).contains("Travel")
                .contains("WELCOME10").contains("monthly installment");
    }

    // --- Validation failures (400) ---

    @Test
    @DisplayName("Premium of zero returns 400 with field error")
    void createPlan_zeroPremium_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "HEALTH",
                                        BigDecimal.ZERO, 6, startDate, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("premiumAmount"));
    }

    @Test
    @DisplayName("Installment count above 12 returns 400")
    void createPlan_tooManyInstallments_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "HEALTH",
                                        new BigDecimal("1200.00"), 13, startDate, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("installmentCount"));
    }

    @Test
    @DisplayName("Malformed JSON body returns 400")
    void createPlan_malformedBody_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not valid json"))
                .andExpect(status().isBadRequest());
    }

    // --- Business rule failures (422) ---

    @Test
    @DisplayName("Unknown category returns 422")
    void createPlan_unknownCategory_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "PET",
                                        new BigDecimal("1200.00"), 6, startDate, null))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Unknown insurance category")));
    }

    @Test
    @DisplayName("Premium below minimum returns 422")
    void createPlan_belowMinimumPremium_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "HEALTH",
                                        new BigDecimal("50.00"), 6, startDate, null))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("at least")));
    }

    @Test
    @DisplayName("Past start date returns 422")
    void createPlan_pastStartDate_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "HEALTH",
                                        new BigDecimal("1200.00"), 6, LocalDate.now().minusDays(1), null))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("past")));
    }

    @Test
    @DisplayName("Expired promo code returns 422")
    void createPlan_expiredPromoCode_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "HEALTH",
                                        new BigDecimal("1200.00"), 6, startDate, "RAMADAN25"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("expired")));
    }

    @Test
    @DisplayName("Not-yet-valid promo code returns 422")
    void createPlan_futurePromoCode_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "HEALTH",
                                        new BigDecimal("1200.00"), 6, startDate, "NEWYEAR50"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Unknown promo code returns 422")
    void createPlan_unknownPromoCode_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(uniquePolicy(), "HEALTH",
                                        new BigDecimal("1200.00"), 6, startDate, "DOESNOTEXIST"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("not found")));
    }

    @Test
    @DisplayName("Duplicate active plan for the same policy returns 422")
    void createPlan_duplicateActivePolicy_rejected() throws Exception {
        String policy = uniquePolicy();
        createPlan(policy, "HEALTH", "1200.00", 6, startDate, null);
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreatePlanRequest(policy, "HEALTH",
                                        new BigDecimal("1200.00"), 6, startDate, null))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("already exists")));
    }

    // --- Not found (404) ---

    @Test
    @DisplayName("GET unknown plan id returns 404")
    void getPlan_notFound() throws Exception {
        mockMvc.perform(get("/api/v1/plans/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET summary for unknown plan id returns 404")
    void getSummary_notFound() throws Exception {
        mockMvc.perform(get("/api/v1/plans/{id}/summary", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Non-numeric plan id returns 400")
    void getPlan_nonNumericId_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/plans/{id}", "abc"))
                .andExpect(status().isBadRequest());
    }
}
