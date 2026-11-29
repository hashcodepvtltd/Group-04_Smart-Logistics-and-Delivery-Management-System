package com.logiflow.warehouse.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.warehouse.dto.*;
import com.logiflow.warehouse.entity.TaskStatus;
import com.logiflow.warehouse.exception.GlobalExceptionHandler;
import com.logiflow.warehouse.exception.InvalidTaskStateException;
import com.logiflow.warehouse.exception.WarehouseNotFoundException;
import com.logiflow.warehouse.service.WarehouseService;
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

@WebMvcTest(controllers = WarehouseController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class WarehouseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private WarehouseService warehouseService;

    private WarehouseResponse sampleWarehouse;
    private FulfillmentTaskResponse sampleTask;

    @BeforeEach
    void setUp() {
        sampleWarehouse = WarehouseResponse.builder()
                .id(1L)
                .code("WH-CMB-01")
                .name("Colombo Central Hub")
                .city("Colombo")
                .address("100 Logistics Way")
                .capacity(50000)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sampleTask = FulfillmentTaskResponse.builder()
                .id(1L)
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .warehouseId(1L)
                .status(TaskStatus.PENDING_PICK)
                .assignedStaff("John Staff")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/warehouses: Registers new warehouse and returns 201 Created")
    void createWarehouse_Success() throws Exception {
        CreateWarehouseRequest request = CreateWarehouseRequest.builder()
                .code("WH-CMB-01")
                .name("Colombo Central Hub")
                .city("Colombo")
                .address("100 Logistics Way")
                .capacity(50000)
                .active(true)
                .build();

        when(warehouseService.createWarehouse(any(CreateWarehouseRequest.class))).thenReturn(sampleWarehouse);

        mockMvc.perform(post("/api/warehouses")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("WH-CMB-01"))
                .andExpect(jsonPath("$.city").value("Colombo"));
    }

    @Test
    @DisplayName("POST /api/warehouses: Returns 400 Bad Request on validation error")
    void createWarehouse_ValidationError() throws Exception {
        CreateWarehouseRequest invalidRequest = CreateWarehouseRequest.builder()
                .code("")
                .name("")
                .capacity(0)
                .build();

        mockMvc.perform(post("/api/warehouses")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("GET /api/warehouses: Returns all warehouses with 200 OK")
    void getAllWarehouses_Success() throws Exception {
        when(warehouseService.getAllWarehouses()).thenReturn(List.of(sampleWarehouse));

        mockMvc.perform(get("/api/warehouses")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("WH-CMB-01"));
    }

    @Test
    @DisplayName("GET /api/warehouses/{id}: Returns warehouse by ID with 200 OK")
    void getWarehouseById_Success() throws Exception {
        when(warehouseService.getWarehouseById(1L)).thenReturn(sampleWarehouse);

        mockMvc.perform(get("/api/warehouses/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("WH-CMB-01"));
    }

    @Test
    @DisplayName("GET /api/warehouses/{id}: Returns 404 Not Found when ID does not exist")
    void getWarehouseById_NotFound() throws Exception {
        when(warehouseService.getWarehouseById(999L)).thenThrow(new WarehouseNotFoundException("Warehouse not found with id: 999"));

        mockMvc.perform(get("/api/warehouses/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /api/warehouses/tasks: Returns fulfillment tasks with 200 OK")
    void getTasks_Success() throws Exception {
        when(warehouseService.getTasks(any(), any())).thenReturn(List.of(sampleTask));

        mockMvc.perform(get("/api/warehouses/tasks")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].status").value("PENDING_PICK"));
    }

    @Test
    @DisplayName("POST /api/warehouses/tasks: Manually assigns task and returns 201 Created")
    void assignTask_Success() throws Exception {
        AssignTaskRequest request = AssignTaskRequest.builder()
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .warehouseId(1L)
                .assignedStaff("John Staff")
                .build();

        when(warehouseService.assignTask(any(AssignTaskRequest.class))).thenReturn(sampleTask);

        mockMvc.perform(post("/api/warehouses/tasks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(100))
                .andExpect(jsonPath("$.warehouseId").value(1));
    }

    @Test
    @DisplayName("PATCH /api/warehouses/tasks/{id}/status: Advances task status and returns 200 OK")
    void updateTaskStatus_Success() throws Exception {
        UpdateTaskStatusRequest request = UpdateTaskStatusRequest.builder()
                .status(TaskStatus.PICKING)
                .assignedStaff("Picker Dave")
                .build();

        sampleTask.setStatus(TaskStatus.PICKING);
        sampleTask.setAssignedStaff("Picker Dave");
        when(warehouseService.updateTaskStatus(eq(1L), eq(TaskStatus.PICKING), eq("Picker Dave")))
                .thenReturn(sampleTask);

        mockMvc.perform(patch("/api/warehouses/tasks/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKING"))
                .andExpect(jsonPath("$.assignedStaff").value("Picker Dave"));
    }

    @Test
    @DisplayName("PATCH /api/warehouses/tasks/{id}/status: Returns 400 Bad Request on invalid transition")
    void updateTaskStatus_InvalidTransition() throws Exception {
        UpdateTaskStatusRequest request = UpdateTaskStatusRequest.builder()
                .status(TaskStatus.PENDING_PICK)
                .build();

        when(warehouseService.updateTaskStatus(eq(1L), eq(TaskStatus.PENDING_PICK), any()))
                .thenThrow(new InvalidTaskStateException("Cannot transition task backwards"));

        mockMvc.perform(patch("/api/warehouses/tasks/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Cannot transition task backwards"));
    }
}
