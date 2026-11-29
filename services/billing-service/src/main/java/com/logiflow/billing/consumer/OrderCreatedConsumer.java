package com.logiflow.billing.consumer;

import com.logiflow.billing.config.RabbitMQConfig;
import com.logiflow.billing.event.OrderCreatedEvent;
import com.logiflow.billing.service.BillingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderCreatedConsumer {

    private final BillingService billingService;

    @RabbitListener(queues = RabbitMQConfig.ORDER_CREATED_QUEUE)
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Received OrderCreatedEvent for order ID: {}, orderNumber: {}",
                event.getOrderId(), event.getOrderNumber());
        try {
            billingService.createInvoiceFromOrderCreated(event);
        } catch (Exception ex) {
            log.error("Failed to process OrderCreatedEvent for order: {}", event.getOrderNumber(), ex);
            throw ex;
        }
    }
}
