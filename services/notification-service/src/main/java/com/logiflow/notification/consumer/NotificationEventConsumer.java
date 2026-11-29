package com.logiflow.notification.consumer;

import com.logiflow.notification.config.RabbitMQConfig;
import com.logiflow.notification.event.*;
import com.logiflow.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventConsumer {

    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_CREATED)
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Received order.created event for order: {}", event.getOrderNumber());
        try {
            notificationService.handleOrderCreated(event);
        } catch (Exception ex) {
            log.error("Failed to process order.created for order: {}", event.getOrderNumber(), ex);
            throw ex;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_CANCELLED)
    public void handleOrderCancelled(OrderCancelledEvent event) {
        log.info("Received order.cancelled event for order: {}", event.getOrderNumber());
        try {
            notificationService.handleOrderCancelled(event);
        } catch (Exception ex) {
            log.error("Failed to process order.cancelled for order: {}", event.getOrderNumber(), ex);
            throw ex;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_DISPATCHED)
    public void handleOrderDispatched(OrderDispatchedEvent event) {
        log.info("Received order.dispatched event for order: {}", event.getOrderNumber());
        try {
            notificationService.handleOrderDispatched(event);
        } catch (Exception ex) {
            log.error("Failed to process order.dispatched for order: {}", event.getOrderNumber(), ex);
            throw ex;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_DELIVERY_STATUS)
    public void handleDeliveryStatusUpdated(DeliveryStatusUpdatedEvent event) {
        log.info("Received delivery.status.updated event for tracking: {}", event.getTrackingNumber());
        try {
            notificationService.handleDeliveryStatusUpdated(event);
        } catch (Exception ex) {
            log.error("Failed to process delivery.status.updated for tracking: {}", event.getTrackingNumber(), ex);
            throw ex;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PAYMENT_COMPLETED)
    public void handlePaymentCompleted(PaymentCompletedEvent event) {
        log.info("Received payment.completed event for invoice: {}", event.getInvoiceNumber());
        try {
            notificationService.handlePaymentCompleted(event);
        } catch (Exception ex) {
            log.error("Failed to process payment.completed for invoice: {}", event.getInvoiceNumber(), ex);
            throw ex;
        }
    }
}
