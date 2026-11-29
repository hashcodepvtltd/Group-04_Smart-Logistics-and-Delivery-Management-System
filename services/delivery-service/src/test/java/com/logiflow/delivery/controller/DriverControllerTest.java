package com.logiflow.delivery.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.delivery.dto.CreateDriverRequest;
import com.logiflow.delivery.dto.DriverResponse;
import com.logiflow.delivery.dto.UpdateDriverAvailabilityRequest;
import com.logiflow.delivery.entity.VehicleType;
import com.logiflow.delivery.exception.GlobalExceptionHandler;
import com.logiflow.delivery.service.DriverService;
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

@WebMvcTest(controllers = DriverController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class DriverControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DriverService driverService;

    private DriverResponse sampleDriver;

    @BeforeEach
    void setUp() {
        sampleDriver = DriverResponse.builder()
                .id(1L)
                .fullName("Sunil Fernando")
                .phone("+94-77-1234567")
                .licenseNumber("B1234567")
                .vehicleNumber("WP-CAR-1234")
                .vehicleType(VehicleType.VAN)
                .available(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/drivers: Registers driver and returns 201 Created")
    void registerDriver_Success() throws Exception {
        CreateDriverRequest request = CreateDriverRequest.builder()
                .fullName("Sunil Fernando")
                .phone("+94-77-1234567")
                .licenseNumber("B1234567")
                .vehicleNumber("WP-CAR-1234")
                .vehicleType(VehicleType.VAN)
                .available(true)
                .build();

        when(driverService.createDriver(any(CreateDriverRequest.class))).thenReturn(sampleDriver);

        mockMvc.perform(post("/api/drivers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Sunil Fernando"))
                .andExpect(jsonPath("$.licenseNumber").value("B1234567"));
    }

    @Test
    @DisplayName("POST /api/drivers: Validation error returns 400 Bad Request")
    void registerDriver_ValidationError() throws Exception {
        CreateDriverRequest invalidRequest = CreateDriverRequest.builder()
                .fullName("")
                .phone("")
                .licenseNumber("")
                .build();

        mockMvc.perform(post("/api/drivers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("GET /api/drivers: Returns list of drivers with 200 OK")
    void getAllDrivers_Success() throws Exception {
        when(driverService.getAllDrivers(any())).thenReturn(List.of(sampleDriver));

        mockMvc.perform(get("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Sunil Fernando"));
    }

    @Test
    @DisplayName("PATCH /api/drivers/{id}/availability: Toggles availability and returns 200 OK")
    void updateAvailability_Success() throws Exception {
        UpdateDriverAvailabilityRequest request = UpdateDriverAvailabilityRequest.builder()
                .available(false)
                .build();

        sampleDriver.setAvailable(false);
        when(driverService.updateDriverAvailability(eq(1L), eq(false))).thenReturn(sampleDriver);

        mockMvc.perform(patch("/api/drivers/1/availability")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }
}
