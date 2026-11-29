package com.logiflow.notification.service;

import com.logiflow.notification.dto.NotificationResponse;
import com.logiflow.notification.dto.SendNotificationRequest;
import com.logiflow.notification.entity.Notification;
import com.logiflow.notification.entity.NotificationChannel;
import com.logiflow.notification.entity.NotificationStatus;
import com.logiflow.notification.event.*;
import com.logiflow.notification.exception.NotificationNotFoundException;
import com.logiflow.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationDispatcher notificationDispatcher;

    @InjectMocks
    private NotificationService notificationService;

    private Notification sampleNotification;

    @BeforeEach
    void setUp() {
        sampleNotification = Notification.builder()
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
    @DisplayName("Should send manual notification successfully")
    void testSendNotification_Success() {
        SendNotificationRequest request = SendNotificationRequest.builder()
                .channel(NotificationChannel.EMAIL)
                .recipientEmail("user@logiflow.io")
                .recipientId(10L)
                .subject("Important Update")
                .message("Your delivery address was updated.")
                .referenceId("REF-123")
                .eventType("MANUAL")
                .build();

        doNothing().when(notificationDispatcher).dispatch(any(Notification.class));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
            Notification n = invocation.getArgument(0);
            n.setId(1L);
            return n;
        });

        NotificationResponse response = notificationService.sendNotification(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(NotificationStatus.SENT, response.getStatus());
        assertEquals("Important Update", response.getSubject());
        verify(notificationDispatcher, times(1)).dispatch(any(Notification.class));
        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should handle OrderCreatedEvent and dispatch email")
    void testHandleOrderCreated() {
        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(100L)
                .orderNumber("ORD-100")
                .customerId(5L)
                .shippingAddress("123 Street")
                .totalAmount(new BigDecimal("150.00"))
                .createdAt(LocalDateTime.now())
                .build();

        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.handleOrderCreated(event);

        assertNotNull(response);
        assertEquals("ORDER_CREATED", response.getEventType());
        assertEquals("ORD-100", response.getReferenceId());
        assertEquals(NotificationChannel.EMAIL, response.getChannel());
        assertEquals(NotificationStatus.SENT, response.getStatus());
        verify(notificationDispatcher, times(1)).dispatch(any(Notification.class));
    }

    @Test
    @DisplayName("Should handle OrderCancelledEvent and dispatch email")
    void testHandleOrderCancelled() {
        OrderCancelledEvent event = OrderCancelledEvent.builder()
                .orderId(100L)
                .orderNumber("ORD-100")
                .customerId(5L)
                .reason("Customer request")
                .cancelledAt(LocalDateTime.now())
                .build();

        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.handleOrderCancelled(event);

        assertNotNull(response);
        assertEquals("ORDER_CANCELLED", response.getEventType());
        assertEquals(NotificationStatus.SENT, response.getStatus());
    }

    @Test
    @DisplayName("Should handle OrderDispatchedEvent and dispatch push notification")
    void testHandleOrderDispatched() {
        OrderDispatchedEvent event = OrderDispatchedEvent.builder()
                .orderId(100L)
                .orderNumber("ORD-100")
                .warehouseId(1L)
                .dispatchedAt(LocalDateTime.now())
                .build();

        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.handleOrderDispatched(event);

        assertNotNull(response);
        assertEquals("ORDER_DISPATCHED", response.getEventType());
        assertEquals(NotificationChannel.PUSH, response.getChannel());
    }

    @Test
    @DisplayName("Should handle DeliveryStatusUpdatedEvent and dispatch SMS")
    void testHandleDeliveryStatusUpdated() {
        DeliveryStatusUpdatedEvent event = DeliveryStatusUpdatedEvent.builder()
                .deliveryId(1L)
                .orderId(100L)
                .orderNumber("ORD-100")
                .trackingNumber("TRK-100")
                .status("OUT_FOR_DELIVERY")
                .location("Highway Mile 10")
                .updatedAt(LocalDateTime.now())
                .build();

        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.handleDeliveryStatusUpdated(event);

        assertNotNull(response);
        assertEquals("DELIVERY_STATUS_UPDATED", response.getEventType());
        assertEquals("TRK-100", response.getReferenceId());
        assertEquals(NotificationChannel.SMS, response.getChannel());
    }

    @Test
    @DisplayName("Should handle PaymentCompletedEvent and dispatch receipt email")
    void testHandlePaymentCompleted() {
        PaymentCompletedEvent event = PaymentCompletedEvent.builder()
                .invoiceId(200L)
                .invoiceNumber("INV-200")
                .orderId(100L)
                .orderNumber("ORD-100")
                .amount(new BigDecimal("150.00"))
                .paymentMethod("CARD")
                .paidAt(LocalDateTime.now())
                .build();

        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.handlePaymentCompleted(event);

        assertNotNull(response);
        assertEquals("PAYMENT_COMPLETED", response.getEventType());
        assertEquals("INV-200", response.getReferenceId());
        assertEquals(NotificationChannel.EMAIL, response.getChannel());
    }

    @Test
    @DisplayName("Should return notification by ID when found")
    void testGetNotificationById_Success() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(sampleNotification));

        NotificationResponse response = notificationService.getNotificationById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("ORD-20261119-001", response.getReferenceId());
    }

    @Test
    @DisplayName("Should throw NotificationNotFoundException when ID does not exist")
    void testGetNotificationById_NotFound() {
        when(notificationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotificationNotFoundException.class, () -> notificationService.getNotificationById(999L));
    }

    @Test
    @DisplayName("Should retry failed notification")
    void testRetryNotification_Success() {
        sampleNotification.setStatus(NotificationStatus.FAILED);
        sampleNotification.setErrorMessage("Connection timeout");

        when(notificationRepository.findById(1L)).thenReturn(Optional.of(sampleNotification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.retryNotification(1L);

        assertEquals(NotificationStatus.SENT, response.getStatus());
        assertNull(response.getErrorMessage());
        verify(notificationDispatcher, times(1)).dispatch(sampleNotification);
    }
}
