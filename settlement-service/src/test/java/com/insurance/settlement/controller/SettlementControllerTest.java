package com.insurance.settlement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.settlement.dto.SettlementRequest;
import com.insurance.settlement.entity.Settlement;
import com.insurance.settlement.exception.GlobalExceptionHandler;
import com.insurance.settlement.service.SettlementService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SettlementController.class)
@Import(GlobalExceptionHandler.class)
class SettlementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SettlementService settlementService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST /api/v1/settlements - Returns 201 Created on valid settlement")
    void testProcessSettlement_ReturnsCreated() throws Exception {
        SettlementRequest req = new SettlementRequest(34L, 37L, new BigDecimal("15000.00"));
        Settlement settlement = new Settlement(34L, 37L, new BigDecimal("15000.00"), "SUCCESS");
        settlement.setSettlementId(1L);

        when(settlementService.processSettlement(any(SettlementRequest.class))).thenReturn(settlement);

        mockMvc.perform(post("/api/v1/settlements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.settlementId").value(1L))
                .andExpect(jsonPath("$.claimId").value(34L))
                .andExpect(jsonPath("$.approvedAmount").value(15000.00))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
    }

    @Test
    @DisplayName("POST /api/v1/settlements - Returns 400 Bad Request on invalid amount")
    void testProcessSettlement_ReturnsBadRequest() throws Exception {
        SettlementRequest req = new SettlementRequest(34L, 37L, new BigDecimal("-100.00"));

        when(settlementService.processSettlement(any(SettlementRequest.class)))
                .thenThrow(new IllegalArgumentException("Approved settlement amount must be positive"));

        mockMvc.perform(post("/api/v1/settlements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Approved settlement amount must be positive"));
    }

    @Test
    @DisplayName("POST /api/v1/settlements - Returns 422 Unprocessable Content on coverage deduction failure")
    void testProcessSettlement_ReturnsUnprocessableEntity_OnCoverageDeductFailure() throws Exception {
        SettlementRequest req = new SettlementRequest(34L, 37L, new BigDecimal("15000.00"));

        when(settlementService.processSettlement(any(SettlementRequest.class)))
                .thenThrow(new IllegalStateException("Payment succeeded but coverage deduction failed: Service Unavailable"));

        mockMvc.perform(post("/api/v1/settlements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("Unprocessable Content"))
                .andExpect(jsonPath("$.message").value("Payment succeeded but coverage deduction failed: Service Unavailable"));
    }

    @Test
    @DisplayName("POST /api/v1/settlements - Returns 500 Internal Server Error on unexpected system error")
    void testProcessSettlement_ReturnsInternalServerError_OnUnexpectedException() throws Exception {
        SettlementRequest req = new SettlementRequest(34L, 37L, new BigDecimal("15000.00"));

        when(settlementService.processSettlement(any(SettlementRequest.class)))
                .thenThrow(new RuntimeException("Payment Gateway Timeout"));

        mockMvc.perform(post("/api/v1/settlements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Payment Gateway Timeout"));
    }

    @Test
    @DisplayName("GET /api/v1/settlements/{settlementId} - Returns 200 OK when found")
    void testGetSettlementById_ReturnsOk() throws Exception {
        Settlement settlement = new Settlement(34L, 37L, new BigDecimal("15000.00"), "SUCCESS");
        settlement.setSettlementId(1L);

        when(settlementService.getSettlementById(1L)).thenReturn(settlement);

        mockMvc.perform(get("/api/v1/settlements/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementId").value(1L))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
    }

    @Test
    @DisplayName("GET /api/v1/settlements/{settlementId} - Returns 400 Bad Request when not found")
    void testGetSettlementById_NotFound_ReturnsBadRequest() throws Exception {
        when(settlementService.getSettlementById(999L))
                .thenThrow(new IllegalArgumentException("Settlement not found with ID: 999"));

        mockMvc.perform(get("/api/v1/settlements/999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Settlement not found with ID: 999"));
    }

    @Test
    @DisplayName("GET /api/v1/settlements/claim/{claimId} - Returns 200 OK when found")
    void testGetSettlementByClaimId_ReturnsOk() throws Exception {
        Settlement settlement = new Settlement(34L, 37L, new BigDecimal("15000.00"), "SUCCESS");
        settlement.setSettlementId(1L);

        when(settlementService.getSettlementByClaimId(34L)).thenReturn(settlement);

        mockMvc.perform(get("/api/v1/settlements/claim/34"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementId").value(1L))
                .andExpect(jsonPath("$.claimId").value(34L));
    }

    @Test
    @DisplayName("GET /api/v1/settlements/claim/{claimId} - Returns 400 Bad Request when not found")
    void testGetSettlementByClaimId_NotFound_ReturnsBadRequest() throws Exception {
        when(settlementService.getSettlementByClaimId(999L))
                .thenThrow(new IllegalArgumentException("Settlement not found for claim ID: 999"));

        mockMvc.perform(get("/api/v1/settlements/claim/999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Settlement not found for claim ID: 999"));
    }
}
