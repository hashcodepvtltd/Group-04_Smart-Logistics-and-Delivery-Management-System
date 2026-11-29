package com.logiflow.product.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.product.entity.Product;
import com.logiflow.product.exception.ProductNotFoundException;
import com.logiflow.product.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProductController.class)
@AutoConfigureMockMvc
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @Test
    @DisplayName("GET /api/products: Returns list of products with 200 OK")
    @WithMockUser
    void getAllProducts_Success() throws Exception {
        Product p = Product.builder()
                .id(1L)
                .sku("SKU-BOX-100")
                .name("Shipping Box")
                .description("Cardboard Box")
                .weight(0.5)
                .dimensions("30x20x10 cm")
                .build();

        when(productService.getAllProducts()).thenReturn(List.of(p));

        mockMvc.perform(get("/api/products")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("SKU-BOX-100"))
                .andExpect(jsonPath("$[0].weight").value(0.5));
    }

    @Test
    @DisplayName("GET /api/products/{id}: Returns product when found")
    @WithMockUser
    void getProductById_Found() throws Exception {
        Product p = Product.builder()
                .id(1L)
                .sku("SKU-BOX-100")
                .name("Shipping Box")
                .weight(0.5)
                .build();

        when(productService.getProductById(1L)).thenReturn(p);

        mockMvc.perform(get("/api/products/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.sku").value("SKU-BOX-100"));
    }

    @Test
    @DisplayName("GET /api/products/{id}: Returns 404 when product is not found")
    @WithMockUser
    void getProductById_NotFound() throws Exception {
        when(productService.getProductById(999L)).thenThrow(new ProductNotFoundException(999L));

        mockMvc.perform(get("/api/products/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/products: Creates and returns product with 201 Created")
    @WithMockUser
    void createProduct_Success() throws Exception {
        Product p = Product.builder()
                .id(2L)
                .sku("SKU-TAPE-01")
                .name("Packing Tape")
                .weight(0.2)
                .dimensions("10x10x5 cm")
                .build();

        when(productService.createProduct(any(Product.class))).thenReturn(p);

        mockMvc.perform(post("/api/products")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(p)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("SKU-TAPE-01"));
    }
}
