package com.logiflow.notification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.notification.dto.NotificationResponse;
import com.logiflow.notification.dto.SendNotificationRequest;
import com.logiflow.notification.entity.NotificationChannel;
import com.logiflow.notification.entity.NotificationStatus;
import com.logiflow.notification.exception.GlobalExceptionHandler;
import com.logiflow.notification.exception.NotificationNotFoundException;
import com.logiflow.notification.service.NotificationService;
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

@WebMvcTest(controllers = NotificationController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NotificationService notificationService;

    private NotificationResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = NotificationResponse.builder()
                .id(1L)
                .recipientId(10L)
                .recipientEmail("user@logiflow.io")
                .channel(NotificationChannel.EMAIL)
                .eventType("ORDER_CREATED")
                .referenceId("ORD-20261119-001")
                .subject("Order Confirmation - ORD-20261119-001")
                .message("Thank you for your order!")
                .status(NotificationStatus.SENT)
                .sentAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/notifications/send: Triggers notification and returns 201 Created")
    void sendNotification_Success() throws Exception {
        SendNotificationRequest request = SendNotificationRequest.builder()
                .channel(NotificationChannel.EMAIL)
                .recipientEmail("user@logiflow.io")
                .subject("Manual Alert")
                .message("Delivery delay alert")
                .referenceId("ORD-101")
                .build();

        when(notificationService.sendNotification(any(SendNotificationRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/notifications/send")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("SENT"));
    }

    @Test
    @DisplayName("POST /api/notifications/send: Validation failure returns 400 Bad Request")
    void sendNotification_ValidationError() throws Exception {
        SendNotificationRequest invalidRequest = SendNotificationRequest.builder()
                .subject("")
                .message("")
                .build();

        mockMvc.perform(post("/api/notifications/send")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("GET /api/notifications: Returns all notifications with 200 OK")
    void getAllNotifications_Success() throws Exception {
        when(notificationService.getAllNotifications(any(), any(), any())).thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].referenceId").value("ORD-20261119-001"));
    }

    @Test
    @DisplayName("GET /api/notifications/{id}: Returns notification details by ID with 200 OK")
    void getNotificationById_Success() throws Exception {
        when(notificationService.getNotificationById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/notifications/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("GET /api/notifications/{id}: Returns 404 Not Found when ID does not exist")
    void getNotificationById_NotFound() throws Exception {
        when(notificationService.getNotificationById(999L))
                .thenThrow(new NotificationNotFoundException("Notification not found with id: 999"));

        mockMvc.perform(get("/api/notifications/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /api/notifications/reference/{referenceId}: Returns alert history with 200 OK")
    void getNotificationsByReferenceId_Success() throws Exception {
        when(notificationService.getNotificationsByReferenceId("ORD-20261119-001")).thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/notifications/reference/ORD-20261119-001")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].referenceId").value("ORD-20261119-001"));
    }

    @Test
    @DisplayName("POST /api/notifications/{id}/retry: Retries notification and returns 200 OK")
    void retryNotification_Success() throws Exception {
        when(notificationService.retryNotification(eq(1L))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/notifications/1/retry")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"));
    }
}
