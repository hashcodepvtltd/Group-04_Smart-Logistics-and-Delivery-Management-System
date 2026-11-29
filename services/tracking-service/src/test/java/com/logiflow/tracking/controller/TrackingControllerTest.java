package com.logiflow.tracking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.tracking.dto.AddCheckpointRequest;
import com.logiflow.tracking.dto.ShipmentTrackingResponse;
import com.logiflow.tracking.dto.TrackingCheckpointResponse;
import com.logiflow.tracking.dto.UpdateEtaRequest;
import com.logiflow.tracking.exception.GlobalExceptionHandler;
import com.logiflow.tracking.exception.TrackingNotFoundException;
import com.logiflow.tracking.service.TrackingService;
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

@WebMvcTest(controllers = TrackingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class TrackingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TrackingService trackingService;

    private ShipmentTrackingResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = ShipmentTrackingResponse.builder()
                .id(1L)
                .trackingNumber("TRK-2026-ABCD1234")
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .currentStatus("OUT_FOR_DELIVERY")
                .currentLocation("Central Hub")
                .checkpoints(List.of(
                        TrackingCheckpointResponse.builder()
                                .id(1L)
                                .status("OUT_FOR_DELIVERY")
                                .location("Central Hub")
                                .timestamp(LocalDateTime.now())
                                .build()
                ))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("GET /api/tracking/{trackingNumber}: Returns tracking details with 200 OK")
    void getTrackingByTrackingNumber_Success() throws Exception {
        when(trackingService.getTrackingByTrackingNumber("TRK-2026-ABCD1234")).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/tracking/TRK-2026-ABCD1234")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.trackingNumber").value("TRK-2026-ABCD1234"))
                .andExpect(jsonPath("$.currentStatus").value("OUT_FOR_DELIVERY"));
    }

    @Test
    @DisplayName("GET /api/tracking/{trackingNumber}: Returns 404 Not Found when tracking number does not exist")
    void getTrackingByTrackingNumber_NotFound() throws Exception {
        when(trackingService.getTrackingByTrackingNumber("TRK-UNKNOWN"))
                .thenThrow(new TrackingNotFoundException("Tracking record not found"));

        mockMvc.perform(get("/api/tracking/TRK-UNKNOWN")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /api/tracking/order/{orderNumber}: Returns tracking by order number with 200 OK")
    void getTrackingByOrderNumber_Success() throws Exception {
        when(trackingService.getTrackingByOrderNumber("ORD-20261119-001")).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/tracking/order/ORD-20261119-001")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber").value("ORD-20261119-001"));
    }

    @Test
    @DisplayName("POST /api/tracking/{trackingNumber}/checkpoints: Appends checkpoint and returns 200 OK")
    void addCheckpoint_Success() throws Exception {
        AddCheckpointRequest request = AddCheckpointRequest.builder()
                .status("IN_TRANSIT")
                .location("Highway Mile 12")
                .latitude(6.90)
                .longitude(79.85)
                .description("In transit on expressway")
                .build();

        sampleResponse.setCurrentStatus("IN_TRANSIT");
        sampleResponse.setCurrentLocation("Highway Mile 12");
        when(trackingService.addCheckpoint(eq("TRK-2026-ABCD1234"), any(AddCheckpointRequest.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(post("/api/tracking/TRK-2026-ABCD1234/checkpoints")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("IN_TRANSIT"));
    }

    @Test
    @DisplayName("POST /api/tracking/{trackingNumber}/checkpoints: Validation error on missing location/status returns 400 Bad Request")
    void addCheckpoint_ValidationError() throws Exception {
        AddCheckpointRequest invalidRequest = AddCheckpointRequest.builder()
                .status("")
                .location("")
                .build();

        mockMvc.perform(post("/api/tracking/TRK-2026-ABCD1234/checkpoints")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("PATCH /api/tracking/{trackingNumber}/eta: Updates ETA and returns 200 OK")
    void updateEta_Success() throws Exception {
        LocalDateTime newEta = LocalDateTime.now().plusHours(3);
        UpdateEtaRequest request = UpdateEtaRequest.builder()
                .estimatedDeliveryTime(newEta)
                .build();

        sampleResponse.setEstimatedDeliveryTime(newEta);
        when(trackingService.updateEta(eq("TRK-2026-ABCD1234"), any(LocalDateTime.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(patch("/api/tracking/TRK-2026-ABCD1234/eta")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
