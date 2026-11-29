package com.logiflow.warehouse.consumer;

import com.logiflow.warehouse.config.RabbitMQConfig;
import com.logiflow.warehouse.event.OrderCreatedEvent;
import com.logiflow.warehouse.service.WarehouseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderCreatedConsumer {

    private final WarehouseService warehouseService;

    @RabbitListener(queues = RabbitMQConfig.ORDER_CREATED_QUEUE)
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Received OrderCreatedEvent via RabbitMQ for order ID: {}, orderNumber: {}",
                event.getOrderId(), event.getOrderNumber());
        try {
            warehouseService.createTaskFromOrderCreated(event);
        } catch (Exception ex) {
            log.error("Failed to process OrderCreatedEvent for order: {}", event.getOrderNumber(), ex);
            throw ex;
        }
    }
}
