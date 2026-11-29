package com.logiflow.notification.consumer;

import com.logiflow.notification.event.*;
import com.logiflow.notification.service.NotificationService;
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
class NotificationEventConsumerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationEventConsumer consumer;

    @Test
    @DisplayName("Should invoke handleOrderCreated on consumer")
    void testHandleOrderCreated() {
        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(1L)
                .orderNumber("ORD-1")
                .totalAmount(BigDecimal.TEN)
                .build();

        consumer.handleOrderCreated(event);
        verify(notificationService, times(1)).handleOrderCreated(event);
    }

    @Test
    @DisplayName("Should invoke handleOrderCancelled on consumer")
    void testHandleOrderCancelled() {
        OrderCancelledEvent event = OrderCancelledEvent.builder()
                .orderId(1L)
                .orderNumber("ORD-1")
                .reason("Cancelled")
                .build();

        consumer.handleOrderCancelled(event);
        verify(notificationService, times(1)).handleOrderCancelled(event);
    }

    @Test
    @DisplayName("Should invoke handleOrderDispatched on consumer")
    void testHandleOrderDispatched() {
        OrderDispatchedEvent event = OrderDispatchedEvent.builder()
                .orderId(1L)
                .orderNumber("ORD-1")
                .warehouseId(2L)
                .build();

        consumer.handleOrderDispatched(event);
        verify(notificationService, times(1)).handleOrderDispatched(event);
    }

    @Test
    @DisplayName("Should invoke handleDeliveryStatusUpdated on consumer")
    void testHandleDeliveryStatusUpdated() {
        DeliveryStatusUpdatedEvent event = DeliveryStatusUpdatedEvent.builder()
                .trackingNumber("TRK-1")
                .status("OUT_FOR_DELIVERY")
                .build();

        consumer.handleDeliveryStatusUpdated(event);
        verify(notificationService, times(1)).handleDeliveryStatusUpdated(event);
    }

    @Test
    @DisplayName("Should invoke handlePaymentCompleted on consumer")
    void testHandlePaymentCompleted() {
        PaymentCompletedEvent event = PaymentCompletedEvent.builder()
                .invoiceNumber("INV-1")
                .amount(BigDecimal.TEN)
                .build();

        consumer.handlePaymentCompleted(event);
        verify(notificationService, times(1)).handlePaymentCompleted(event);
    }
}
