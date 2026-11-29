package com.logiflow.billing.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logiflow.billing.dto.*;
import com.logiflow.billing.entity.InvoiceStatus;
import com.logiflow.billing.entity.PaymentMethod;
import com.logiflow.billing.entity.ServiceType;
import com.logiflow.billing.exception.GlobalExceptionHandler;
import com.logiflow.billing.exception.InvoiceNotFoundException;
import com.logiflow.billing.service.BillingService;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = BillingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class BillingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BillingService billingService;

    private InvoiceResponse sampleInvoice;

    @BeforeEach
    void setUp() {
        sampleInvoice = InvoiceResponse.builder()
                .id(1L)
                .invoiceNumber("INV-2026-ABCD1234")
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .customerId(10L)
                .subtotal(new BigDecimal("100.00"))
                .shippingFee(new BigDecimal("15.00"))
                .taxAmount(new BigDecimal("8.00"))
                .totalAmount(new BigDecimal("123.00"))
                .status(InvoiceStatus.PENDING)
                .paymentMethod(PaymentMethod.CARD)
                .transactions(List.of())
                .issuedAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/billing/calculate-shipping: Calculates estimated shipping fee with 200 OK")
    void calculateShipping_Success() throws Exception {
        ShippingCalculationRequest request = ShippingCalculationRequest.builder()
                .weightKg(2.5)
                .distanceKm(30.0)
                .serviceType(ServiceType.STANDARD)
                .build();

        ShippingCalculationResponse response = ShippingCalculationResponse.builder()
                .actualWeightKg(2.5)
                .chargeableWeightKg(2.5)
                .totalShippingFee(new BigDecimal("26.25"))
                .serviceType(ServiceType.STANDARD)
                .build();

        when(billingService.calculateShipping(any(ShippingCalculationRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/billing/calculate-shipping")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chargeableWeightKg").value(2.5))
                .andExpect(jsonPath("$.totalShippingFee").value(26.25));
    }

    @Test
    @DisplayName("POST /api/billing/invoices: Creates invoice and returns 201 Created")
    void createInvoice_Success() throws Exception {
        CreateInvoiceRequest request = CreateInvoiceRequest.builder()
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .customerId(10L)
                .subtotal(new BigDecimal("100.00"))
                .shippingFee(new BigDecimal("15.00"))
                .build();

        when(billingService.createInvoice(any(CreateInvoiceRequest.class))).thenReturn(sampleInvoice);

        mockMvc.perform(post("/api/billing/invoices")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.invoiceNumber").value("INV-2026-ABCD1234"));
    }

    @Test
    @DisplayName("POST /api/billing/invoices: Returns 400 Bad Request on invalid payload")
    void createInvoice_ValidationError() throws Exception {
        CreateInvoiceRequest invalidRequest = CreateInvoiceRequest.builder()
                .orderId(null)
                .orderNumber("")
                .build();

        mockMvc.perform(post("/api/billing/invoices")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    @DisplayName("GET /api/billing/invoices: Returns invoices with 200 OK")
    void getAllInvoices_Success() throws Exception {
        when(billingService.getAllInvoices(any(), any())).thenReturn(List.of(sampleInvoice));

        mockMvc.perform(get("/api/billing/invoices")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].invoiceNumber").value("INV-2026-ABCD1234"));
    }

    @Test
    @DisplayName("GET /api/billing/invoices/{id}: Returns invoice details with 200 OK")
    void getInvoiceById_Success() throws Exception {
        when(billingService.getInvoiceById(1L)).thenReturn(sampleInvoice);

        mockMvc.perform(get("/api/billing/invoices/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("GET /api/billing/invoices/{id}: Returns 404 Not Found when ID does not exist")
    void getInvoiceById_NotFound() throws Exception {
        when(billingService.getInvoiceById(999L)).thenThrow(new InvoiceNotFoundException("Invoice not found with id: 999"));

        mockMvc.perform(get("/api/billing/invoices/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("POST /api/billing/invoices/{id}/pay: Records payment and returns 200 OK")
    void payInvoice_Success() throws Exception {
        PayInvoiceRequest request = PayInvoiceRequest.builder()
                .paymentMethod(PaymentMethod.CARD)
                .amount(new BigDecimal("123.00"))
                .build();

        sampleInvoice.setStatus(InvoiceStatus.PAID);
        when(billingService.payInvoice(eq(1L), any(PayInvoiceRequest.class))).thenReturn(sampleInvoice);

        mockMvc.perform(post("/api/billing/invoices/1/pay")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    @DisplayName("POST /api/billing/invoices/{id}/cod-reconcile: Records COD reconciliation and returns 200 OK")
    void reconcileCod_Success() throws Exception {
        CodReconcileRequest request = CodReconcileRequest.builder()
                .driverId(5L)
                .amount(new BigDecimal("123.00"))
                .notes("Reconciled")
                .build();

        sampleInvoice.setStatus(InvoiceStatus.PAID);
        sampleInvoice.setPaymentMethod(PaymentMethod.COD);
        when(billingService.reconcileCod(eq(1L), any(CodReconcileRequest.class))).thenReturn(sampleInvoice);

        mockMvc.perform(post("/api/billing/invoices/1/cod-reconcile")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paymentMethod").value("COD"));
    }
}
