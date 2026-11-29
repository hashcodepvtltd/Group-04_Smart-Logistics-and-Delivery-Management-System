package com.logiflow.notification.service;

import com.logiflow.notification.entity.Notification;
import com.logiflow.notification.entity.NotificationChannel;
import com.logiflow.notification.entity.NotificationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class NotificationDispatcherTest {

    private final NotificationDispatcher dispatcher = new NotificationDispatcher();

    @Test
    @DisplayName("Should successfully dispatch EMAIL notification")
    void testDispatch_Email() {
        Notification notification = Notification.builder()
                .channel(NotificationChannel.EMAIL)
                .recipientEmail("user@example.com")
                .subject("Test Email")
                .message("This is a test body")
                .referenceId("REF-001")
                .status(NotificationStatus.PENDING)
                .build();

        assertDoesNotThrow(() -> dispatcher.dispatch(notification));
    }

    @Test
    @DisplayName("Should successfully dispatch SMS notification")
    void testDispatch_Sms() {
        Notification notification = Notification.builder()
                .channel(NotificationChannel.SMS)
                .recipientPhone("+94-77-1234567")
                .subject("SMS Subject")
                .message("Test SMS content")
                .referenceId("REF-002")
                .status(NotificationStatus.PENDING)
                .build();

        assertDoesNotThrow(() -> dispatcher.dispatch(notification));
    }

    @Test
    @DisplayName("Should successfully dispatch PUSH notification")
    void testDispatch_Push() {
        Notification notification = Notification.builder()
                .channel(NotificationChannel.PUSH)
                .recipientId(10L)
                .subject("Push Title")
                .message("Test Push content")
                .referenceId("REF-003")
                .status(NotificationStatus.PENDING)
                .build();

        assertDoesNotThrow(() -> dispatcher.dispatch(notification));
    }
}
