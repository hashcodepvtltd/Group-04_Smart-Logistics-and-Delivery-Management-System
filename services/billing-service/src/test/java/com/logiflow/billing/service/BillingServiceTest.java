package com.logiflow.billing.service;

import com.logiflow.billing.config.RabbitMQConfig;
import com.logiflow.billing.dto.*;
import com.logiflow.billing.entity.*;
import com.logiflow.billing.event.OrderCreatedEvent;
import com.logiflow.billing.event.PaymentCompletedEvent;
import com.logiflow.billing.exception.InvalidPaymentException;
import com.logiflow.billing.exception.InvoiceNotFoundException;
import com.logiflow.billing.repository.InvoiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private BillingService billingService;

    private Invoice sampleInvoice;

    @BeforeEach
    void setUp() {
        sampleInvoice = Invoice.builder()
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
                .transactions(new ArrayList<>())
                .issuedAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should calculate shipping fee for standard delivery")
    void testCalculateShipping_Standard() {
        ShippingCalculationRequest request = ShippingCalculationRequest.builder()
                .weightKg(2.0)
                .distanceKm(20.0)
                .serviceType(ServiceType.STANDARD)
                .build();

        ShippingCalculationResponse response = billingService.calculateShipping(request);

        assertNotNull(response);
        assertEquals(2.0, response.getActualWeightKg());
        assertEquals(2.0, response.getChargeableWeightKg());
        // base = 5.00 + 2*2.50 = 10.00; distance = 20*0.50 = 10.00; service = 0; total = 20.00
        assertEquals(new BigDecimal("20.00"), response.getTotalShippingFee());
        assertEquals(ServiceType.STANDARD, response.getServiceType());
    }

    @Test
    @DisplayName("Should calculate shipping fee using volumetric weight when higher")
    void testCalculateShipping_VolumetricWeight() {
        ShippingCalculationRequest request = ShippingCalculationRequest.builder()
                .weightKg(1.0)
                .distanceKm(10.0)
                .lengthCm(50.0)
                .widthCm(40.0)
                .heightCm(30.0) // 50*40*30 / 5000 = 12 kg
                .serviceType(ServiceType.EXPRESS)
                .build();

        ShippingCalculationResponse response = billingService.calculateShipping(request);

        assertNotNull(response);
        assertEquals(1.0, response.getActualWeightKg());
        assertEquals(12.0, response.getVolumetricWeightKg());
        assertEquals(12.0, response.getChargeableWeightKg());
        assertEquals(ServiceType.EXPRESS, response.getServiceType());
        assertTrue(response.getTotalShippingFee().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    @DisplayName("Should create invoice manually")
    void testCreateInvoice_Success() {
        CreateInvoiceRequest request = CreateInvoiceRequest.builder()
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .customerId(10L)
                .subtotal(new BigDecimal("200.00"))
                .shippingFee(new BigDecimal("20.00"))
                .paymentMethod(PaymentMethod.CARD)
                .build();

        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice inv = invocation.getArgument(0);
            inv.setId(1L);
            inv.setIssuedAt(LocalDateTime.now());
            inv.setUpdatedAt(LocalDateTime.now());
            return inv;
        });

        InvoiceResponse response = billingService.createInvoice(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(new BigDecimal("200.00"), response.getSubtotal());
        assertEquals(new BigDecimal("20.00"), response.getShippingFee());
        assertEquals(new BigDecimal("16.00"), response.getTaxAmount()); // 8% of 200
        assertEquals(new BigDecimal("236.00"), response.getTotalAmount());
        assertEquals(InvoiceStatus.PENDING, response.getStatus());
        assertTrue(response.getInvoiceNumber().startsWith("INV-2026-"));
    }

    @Test
    @DisplayName("Should auto-create invoice from OrderCreatedEvent")
    void testCreateInvoiceFromOrderCreated() {
        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(500L)
                .orderNumber("ORD-500")
                .customerId(25L)
                .shippingAddress("123 Street")
                .totalAmount(new BigDecimal("100.00"))
                .createdAt(LocalDateTime.now())
                .build();

        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice inv = invocation.getArgument(0);
            inv.setId(5L);
            inv.setIssuedAt(LocalDateTime.now());
            inv.setUpdatedAt(LocalDateTime.now());
            return inv;
        });

        InvoiceResponse response = billingService.createInvoiceFromOrderCreated(event);

        assertNotNull(response);
        assertEquals(5L, response.getId());
        assertEquals(500L, response.getOrderId());
        assertEquals("ORD-500", response.getOrderNumber());
        assertEquals(25L, response.getCustomerId());
        assertEquals(InvoiceStatus.PENDING, response.getStatus());
    }

    @Test
    @DisplayName("Should return invoice by ID")
    void testGetInvoiceById_Success() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(sampleInvoice));

        InvoiceResponse response = billingService.getInvoiceById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("INV-2026-ABCD1234", response.getInvoiceNumber());
    }

    @Test
    @DisplayName("Should throw InvoiceNotFoundException when invoice not found")
    void testGetInvoiceById_NotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(InvoiceNotFoundException.class, () -> billingService.getInvoiceById(999L));
    }

    @Test
    @DisplayName("Should process payment, save transaction, and publish PaymentCompletedEvent")
    void testPayInvoice_Success() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(sampleInvoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PayInvoiceRequest request = PayInvoiceRequest.builder()
                .paymentMethod(PaymentMethod.CARD)
                .amount(new BigDecimal("123.00"))
                .transactionReference("TXN-TEST-123")
                .build();

        InvoiceResponse response = billingService.payInvoice(1L, request);

        assertEquals(InvoiceStatus.PAID, response.getStatus());
        assertNotNull(response.getPaidAt());
        assertEquals(1, response.getTransactions().size());
        assertEquals("TXN-TEST-123", response.getTransactions().get(0).getTransactionReference());

        ArgumentCaptor<PaymentCompletedEvent> eventCaptor = ArgumentCaptor.forClass(PaymentCompletedEvent.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_PAYMENT_COMPLETED),
                eventCaptor.capture()
        );

        PaymentCompletedEvent captured = eventCaptor.getValue();
        assertEquals(1L, captured.getInvoiceId());
        assertEquals(new BigDecimal("123.00"), captured.getAmount());
        assertEquals(PaymentMethod.CARD, captured.getPaymentMethod());
    }

    @Test
    @DisplayName("Should throw InvalidPaymentException when paying already paid invoice")
    void testPayInvoice_AlreadyPaid() {
        sampleInvoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(sampleInvoice));

        PayInvoiceRequest request = PayInvoiceRequest.builder()
                .paymentMethod(PaymentMethod.CARD)
                .amount(new BigDecimal("123.00"))
                .build();

        assertThrows(InvalidPaymentException.class, () -> billingService.payInvoice(1L, request));
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    @DisplayName("Should throw InvalidPaymentException when payment amount is insufficient")
    void testPayInvoice_InsufficientAmount() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(sampleInvoice));

        PayInvoiceRequest request = PayInvoiceRequest.builder()
                .paymentMethod(PaymentMethod.CARD)
                .amount(new BigDecimal("50.00")) // Invoice is 123.00
                .build();

        assertThrows(InvalidPaymentException.class, () -> billingService.payInvoice(1L, request));
    }

    @Test
    @DisplayName("Should reconcile COD, record driver ID, and publish PaymentCompletedEvent")
    void testReconcileCod_Success() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(sampleInvoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CodReconcileRequest request = CodReconcileRequest.builder()
                .driverId(7L)
                .amount(new BigDecimal("123.00"))
                .notes("Cash received at customer premises")
                .build();

        InvoiceResponse response = billingService.reconcileCod(1L, request);

        assertEquals(InvoiceStatus.PAID, response.getStatus());
        assertEquals(PaymentMethod.COD, response.getPaymentMethod());
        assertEquals(1, response.getTransactions().size());
        assertEquals(7L, response.getTransactions().get(0).getCollectedByDriverId());

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_PAYMENT_COMPLETED),
                any(PaymentCompletedEvent.class)
        );
    }
}
