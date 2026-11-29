package com.logiflow.delivery.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.delivery.dto.AssignDriverRequest;
import com.logiflow.delivery.dto.DeliveryResponse;
import com.logiflow.delivery.dto.UpdateDeliveryStatusRequest;
import com.logiflow.delivery.entity.DeliveryStatus;
import com.logiflow.delivery.exception.DeliveryNotFoundException;
import com.logiflow.delivery.exception.GlobalExceptionHandler;
import com.logiflow.delivery.exception.InvalidDeliveryStateException;
import com.logiflow.delivery.service.DeliveryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = DeliveryController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class DeliveryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DeliveryService deliveryService;

    private DeliveryResponse sampleDelivery;

    @BeforeEach
    void setUp() {
        sampleDelivery = DeliveryResponse.builder()
                .id(1L)
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .trackingNumber("TRK-2026-ABCD1234")
                .status(DeliveryStatus.PENDING_ASSIGNMENT)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("GET /api/deliveries: Returns all deliveries with 200 OK")
    void getAllDeliveries_Success() throws Exception {
        when(deliveryService.getAllDeliveries(any(), any())).thenReturn(List.of(sampleDelivery));

        mockMvc.perform(get("/api/deliveries")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].trackingNumber").value("TRK-2026-ABCD1234"));
    }

    @Test
    @DisplayName("GET /api/deliveries/{id}: Returns delivery by ID with 200 OK")
    void getDeliveryById_Success() throws Exception {
        when(deliveryService.getDeliveryById(1L)).thenReturn(sampleDelivery);

        mockMvc.perform(get("/api/deliveries/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.orderNumber").value("ORD-20261119-001"));
    }

    @Test
    @DisplayName("GET /api/deliveries/{id}: Returns 404 Not Found when ID does not exist")
    void getDeliveryById_NotFound() throws Exception {
        when(deliveryService.getDeliveryById(999L)).thenThrow(new DeliveryNotFoundException("Delivery not found with id: 999"));

        mockMvc.perform(get("/api/deliveries/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("POST /api/deliveries/{id}/assign: Assigns driver and returns 200 OK")
    void assignDriver_Success() throws Exception {
        AssignDriverRequest request = AssignDriverRequest.builder()
                .driverId(1L)
                .build();

        sampleDelivery.setStatus(DeliveryStatus.ASSIGNED);
        sampleDelivery.setDriverId(1L);
        when(deliveryService.assignDriver(eq(1L), eq(1L))).thenReturn(sampleDelivery);

        mockMvc.perform(post("/api/deliveries/1/assign")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.driverId").value(1));
    }

    @Test
    @DisplayName("PATCH /api/deliveries/{id}/status: Updates status and returns 200 OK")
    void updateDeliveryStatus_Success() throws Exception {
        UpdateDeliveryStatusRequest request = UpdateDeliveryStatusRequest.builder()
                .status(DeliveryStatus.OUT_FOR_DELIVERY)
                .location("Kandy Road, Baseline")
                .build();

        sampleDelivery.setStatus(DeliveryStatus.OUT_FOR_DELIVERY);
        when(deliveryService.updateDeliveryStatus(eq(1L), any(UpdateDeliveryStatusRequest.class)))
                .thenReturn(sampleDelivery);

        mockMvc.perform(patch("/api/deliveries/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OUT_FOR_DELIVERY"));
    }

    @Test
    @DisplayName("PATCH /api/deliveries/{id}/status: Returns 400 Bad Request on invalid transition")
    void updateDeliveryStatus_InvalidTransition() throws Exception {
        UpdateDeliveryStatusRequest request = UpdateDeliveryStatusRequest.builder()
                .status(DeliveryStatus.OUT_FOR_DELIVERY)
                .build();

        when(deliveryService.updateDeliveryStatus(eq(1L), any(UpdateDeliveryStatusRequest.class)))
                .thenThrow(new InvalidDeliveryStateException("Cannot set OUT_FOR_DELIVERY without an assigned driver"));

        mockMvc.perform(patch("/api/deliveries/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Cannot set OUT_FOR_DELIVERY without an assigned driver"));
    }
}
