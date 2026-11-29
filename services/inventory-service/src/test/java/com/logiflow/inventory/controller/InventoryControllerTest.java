package com.logiflow.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.inventory.dto.AddStockRequest;
import com.logiflow.inventory.dto.ReserveStockRequest;
import com.logiflow.inventory.entity.Inventory;
import com.logiflow.inventory.exception.InsufficientStockException;
import com.logiflow.inventory.service.InventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = InventoryController.class)
@AutoConfigureMockMvc
class InventoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private InventoryService inventoryService;

    @Test
    @DisplayName("POST /api/inventory/add - Successfully restocks product")
    @WithMockUser
    void addStock_Success() throws Exception {
        AddStockRequest request = AddStockRequest.builder()
                .productId("SKU-BOX-100")
                .quantity(50)
                .location("Bay-12")
                .build();

        Inventory result = Inventory.builder()
                .id(1L)
                .productId("SKU-BOX-100")
                .totalQuantity(50)
                .availableQuantity(50)
                .reservedQuantity(0)
                .warehouseLocation("Bay-12")
                .build();

        when(inventoryService.addStock(eq("SKU-BOX-100"), eq(50), eq("Bay-12"))).thenReturn(result);

        mockMvc.perform(post("/api/inventory/add")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value("SKU-BOX-100"))
                .andExpect(jsonPath("$.availableQuantity").value(50));
    }

    @Test
    @DisplayName("GET /api/inventory/check - Returns availability response")
    @WithMockUser
    void checkAvailability_Success() throws Exception {
        when(inventoryService.checkStockAvailability("SKU-BOX-100", 10)).thenReturn(true);
        when(inventoryService.getInventoryByProductId("SKU-BOX-100")).thenReturn(
                Inventory.builder().productId("SKU-BOX-100").availableQuantity(25).build()
        );

        mockMvc.perform(get("/api/inventory/check")
                .param("productId", "SKU-BOX-100")
                .param("requiredQuantity", "10")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value("SKU-BOX-100"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.availableQuantity").value(25));
    }

    @Test
    @DisplayName("POST /api/inventory/reserve - Returns 409 Conflict when stock is insufficient")
    @WithMockUser
    void reserveStock_Insufficient_ReturnsConflict() throws Exception {
        ReserveStockRequest request = ReserveStockRequest.builder()
                .productId("SKU-BOX-100")
                .requiredQuantity(100)
                .orderId("ORD-555")
                .build();

        when(inventoryService.reserveStock(any(), any(), any()))
                .thenThrow(new InsufficientStockException("SKU-BOX-100", 100, 20));

        mockMvc.perform(post("/api/inventory/reserve")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}

