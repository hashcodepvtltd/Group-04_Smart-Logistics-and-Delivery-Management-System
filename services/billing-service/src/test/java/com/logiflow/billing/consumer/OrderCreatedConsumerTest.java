package com.logiflow.billing.consumer;

import com.logiflow.billing.event.OrderCreatedEvent;
import com.logiflow.billing.service.BillingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderCreatedConsumerTest {

    @Mock
    private BillingService billingService;

    @InjectMocks
    private OrderCreatedConsumer consumer;

    @Test
    @DisplayName("Should invoke billingService.createInvoiceFromOrderCreated when OrderCreatedEvent received")
    void testHandleOrderCreated() {
        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(12L)
                .orderNumber("ORD-12")
                .customerId(3L)
                .shippingAddress("123 Street")
                .totalAmount(new BigDecimal("150.00"))
                .createdAt(LocalDateTime.now())
                .build();

        consumer.handleOrderCreated(event);

        verify(billingService, times(1)).createInvoiceFromOrderCreated(event);
    }
}
