package com.logiflow.notification.service;

import com.logiflow.notification.dto.NotificationResponse;
import com.logiflow.notification.dto.SendNotificationRequest;
import com.logiflow.notification.entity.Notification;
import com.logiflow.notification.entity.NotificationChannel;
import com.logiflow.notification.entity.NotificationStatus;
import com.logiflow.notification.event.*;
import com.logiflow.notification.exception.NotificationNotFoundException;
import com.logiflow.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationDispatcher notificationDispatcher;

    @Transactional
    public NotificationResponse sendNotification(SendNotificationRequest request) {
        log.info("Sending manual notification via channel: {} to: {}", request.getChannel(),
                request.getRecipientEmail() != null ? request.getRecipientEmail() : request.getRecipientPhone());

        Notification notification = Notification.builder()
                .recipientId(request.getRecipientId())
                .recipientEmail(request.getRecipientEmail())
                .recipientPhone(request.getRecipientPhone())
                .channel(request.getChannel())
                .eventType(request.getEventType() != null ? request.getEventType() : "MANUAL")
                .referenceId(request.getReferenceId())
                .subject(request.getSubject())
                .message(request.getMessage())
                .status(NotificationStatus.PENDING)
                .build();

        try {
            notificationDispatcher.dispatch(notification);
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
        } catch (Exception ex) {
            log.error("Failed to dispatch notification: {}", ex.getMessage());
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(ex.getMessage());
        }

        Notification saved = notificationRepository.save(notification);
        return mapToResponse(saved);
    }

    @Transactional
    public NotificationResponse handleOrderCreated(OrderCreatedEvent event) {
        log.info("Creating order confirmation notification for order: {}", event.getOrderNumber());

        Notification notification = Notification.builder()
                .recipientId(event.getCustomerId())
                .recipientEmail("customer-" + event.getCustomerId() + "@logiflow.io")
                .channel(NotificationChannel.EMAIL)
                .eventType("ORDER_CREATED")
                .referenceId(event.getOrderNumber())
                .subject("Order Confirmation - " + event.getOrderNumber())
                .message("Thank you for your order #" + event.getOrderNumber() +
                        "! We have received your order totaling $" + event.getTotalAmount() +
                        ". It is currently being prepared for fulfillment.")
                .status(NotificationStatus.PENDING)
                .build();

        return dispatchAndSave(notification);
    }

    @Transactional
    public NotificationResponse handleOrderCancelled(OrderCancelledEvent event) {
        log.info("Creating order cancelled notification for order: {}", event.getOrderNumber());

        Notification notification = Notification.builder()
                .recipientId(event.getCustomerId())
                .recipientEmail("customer-" + event.getCustomerId() + "@logiflow.io")
                .channel(NotificationChannel.EMAIL)
                .eventType("ORDER_CANCELLED")
                .referenceId(event.getOrderNumber())
                .subject("Order Cancelled - " + event.getOrderNumber())
                .message("Your order #" + event.getOrderNumber() + " has been cancelled. Reason: " +
                        (event.getReason() != null ? event.getReason() : "Customer request") + ".")
                .status(NotificationStatus.PENDING)
                .build();

        return dispatchAndSave(notification);
    }

    @Transactional
    public NotificationResponse handleOrderDispatched(OrderDispatchedEvent event) {
        log.info("Creating order dispatched notification for order: {}", event.getOrderNumber());

        Notification notification = Notification.builder()
                .channel(NotificationChannel.PUSH)
                .eventType("ORDER_DISPATCHED")
                .referenceId(event.getOrderNumber())
                .subject("Order Dispatched - " + event.getOrderNumber())
                .message("Great news! Your package for order #" + event.getOrderNumber() +
                        " has been packed and dispatched from warehouse hub #" + event.getWarehouseId() + ".")
                .status(NotificationStatus.PENDING)
                .build();

        return dispatchAndSave(notification);
    }

    @Transactional
    public NotificationResponse handleDeliveryStatusUpdated(DeliveryStatusUpdatedEvent event) {
        log.info("Creating delivery status notification for tracking: {}", event.getTrackingNumber());

        Notification notification = Notification.builder()
                .channel(NotificationChannel.SMS)
                .eventType("DELIVERY_STATUS_UPDATED")
                .referenceId(event.getTrackingNumber())
                .subject("Delivery Update - " + event.getTrackingNumber())
                .message("LogiFlow Status Alert: Shipment " + event.getTrackingNumber() +
                        " is now " + event.getStatus() + " near " +
                        (event.getLocation() != null ? event.getLocation() : "Transit Hub") + ".")
                .status(NotificationStatus.PENDING)
                .build();

        return dispatchAndSave(notification);
    }

    @Transactional
    public NotificationResponse handlePaymentCompleted(PaymentCompletedEvent event) {
        log.info("Creating payment completed notification for invoice: {}", event.getInvoiceNumber());

        Notification notification = Notification.builder()
                .channel(NotificationChannel.EMAIL)
                .eventType("PAYMENT_COMPLETED")
                .referenceId(event.getInvoiceNumber())
                .subject("Payment Receipt - " + event.getInvoiceNumber())
                .message("Payment confirmed: $" + event.getAmount() + " received via " +
                        event.getPaymentMethod() + " for order #" + event.getOrderNumber() +
                        " (Invoice: " + event.getInvoiceNumber() + "). Thank you!")
                .status(NotificationStatus.PENDING)
                .build();

        return dispatchAndSave(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getAllNotifications(String eventType, NotificationChannel channel, NotificationStatus status) {
        List<Notification> notifications;

        if (eventType != null) {
            notifications = notificationRepository.findByEventType(eventType);
        } else if (channel != null) {
            notifications = notificationRepository.findByChannel(channel);
        } else if (status != null) {
            notifications = notificationRepository.findByStatus(status);
        } else {
            notifications = notificationRepository.findAll();
        }

        return notifications.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public NotificationResponse getNotificationById(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found with id: " + id));
        return mapToResponse(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsByReferenceId(String referenceId) {
        return notificationRepository.findByReferenceId(referenceId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public NotificationResponse retryNotification(Long id) {
        log.info("Retrying notification delivery for id: {}", id);

        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found with id: " + id));

        try {
            notificationDispatcher.dispatch(notification);
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            notification.setErrorMessage(null);
        } catch (Exception ex) {
            log.error("Retry failed for notification id: {}: {}", id, ex.getMessage());
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(ex.getMessage());
        }

        Notification updated = notificationRepository.save(notification);
        return mapToResponse(updated);
    }

    private NotificationResponse dispatchAndSave(Notification notification) {
        try {
            notificationDispatcher.dispatch(notification);
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
        } catch (Exception ex) {
            log.error("Failed to dispatch {}: {}", notification.getEventType(), ex.getMessage());
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(ex.getMessage());
        }

        Notification saved = notificationRepository.save(notification);
        return mapToResponse(saved);
    }

    public NotificationResponse mapToResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .recipientId(notification.getRecipientId())
                .recipientEmail(notification.getRecipientEmail())
                .recipientPhone(notification.getRecipientPhone())
                .channel(notification.getChannel())
                .eventType(notification.getEventType())
                .referenceId(notification.getReferenceId())
                .subject(notification.getSubject())
                .message(notification.getMessage())
                .status(notification.getStatus())
                .errorMessage(notification.getErrorMessage())
                .sentAt(notification.getSentAt())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
