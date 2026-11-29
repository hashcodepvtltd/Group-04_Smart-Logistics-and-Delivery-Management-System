package com.logiflow.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.order.dto.*;
import com.logiflow.order.entity.OrderStatus;
import com.logiflow.order.exception.GlobalExceptionHandler;
import com.logiflow.order.exception.InvalidOrderStateException;
import com.logiflow.order.exception.OrderNotFoundException;
import com.logiflow.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    private OrderResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = OrderResponse.builder()
                .id(1L)
                .orderNumber("ORD-123456789-ABCD")
                .customerId(10L)
                .shippingAddress("123 Logistics Way, Dallas, TX")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("300.00"))
                .items(List.of(
                        OrderItemResponse.builder()
                                .id(1L)
                                .productSku("SKU-LOGI-001")
                                .productName("Heavy Duty Pallet")
                                .quantity(2)
                                .unitPrice(new BigDecimal("150.00"))
                                .subtotal(new BigDecimal("300.00"))
                                .build()
                ))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/orders: Creates order and returns 201 Created")
    void createOrder_Success() throws Exception {
        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(10L)
                .shippingAddress("123 Logistics Way, Dallas, TX")
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productSku("SKU-LOGI-001")
                                .productName("Heavy Duty Pallet")
                                .quantity(2)
                                .unitPrice(new BigDecimal("150.00"))
                                .build()
                ))
                .build();

        when(orderService.createOrder(any(CreateOrderRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.orderNumber").value("ORD-123456789-ABCD"))
                .andExpect(jsonPath("$.totalAmount").value(300.00))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @DisplayName("POST /api/orders: Validation failure on missing fields returns 400 Bad Request")
    void createOrder_ValidationError() throws Exception {
        CreateOrderRequest invalidRequest = CreateOrderRequest.builder()
                .customerId(null)
                .shippingAddress("")
                .items(List.of())
                .build();

        mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("GET /api/orders: Returns all orders with 200 OK")
    void getAllOrders_Success() throws Exception {
        when(orderService.getAllOrders()).thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].orderNumber").value("ORD-123456789-ABCD"));
    }

    @Test
    @DisplayName("GET /api/orders/{id}: Returns order by ID with 200 OK")
    void getOrderById_Success() throws Exception {
        when(orderService.getOrderById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/orders/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customerId").value(10));
    }

    @Test
    @DisplayName("GET /api/orders/{id}: Returns 404 Not Found when ID does not exist")
    void getOrderById_NotFound() throws Exception {
        when(orderService.getOrderById(999L)).thenThrow(new OrderNotFoundException("Order not found with id: 999"));

        mockMvc.perform(get("/api/orders/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Order not found with id: 999"));
    }

    @Test
    @DisplayName("PATCH /api/orders/{id}/status: Updates status and returns 200 OK")
    void updateOrderStatus_Success() throws Exception {
        UpdateOrderStatusRequest request = UpdateOrderStatusRequest.builder()
                .status(OrderStatus.CONFIRMED)
                .build();

        sampleResponse.setStatus(OrderStatus.CONFIRMED);
        when(orderService.updateOrderStatus(eq(1L), eq(OrderStatus.CONFIRMED))).thenReturn(sampleResponse);

        mockMvc.perform(patch("/api/orders/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    @DisplayName("POST /api/orders/{id}/cancel: Cancels order and returns 200 OK")
    void cancelOrder_Success() throws Exception {
        CancelOrderRequest request = CancelOrderRequest.builder()
                .reason("Change of delivery schedule")
                .build();

        sampleResponse.setStatus(OrderStatus.CANCELLED);
        when(orderService.cancelOrder(eq(1L), eq("Change of delivery schedule"))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/orders/1/cancel")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("POST /api/orders/{id}/cancel: Returns 400 Bad Request on invalid state transition")
    void cancelOrder_InvalidState() throws Exception {
        when(orderService.cancelOrder(eq(1L), any()))
                .thenThrow(new InvalidOrderStateException("Cannot cancel order with status: SHIPPED"));

        mockMvc.perform(post("/api/orders/1/cancel")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Cannot cancel order with status: SHIPPED"));
    }
}
