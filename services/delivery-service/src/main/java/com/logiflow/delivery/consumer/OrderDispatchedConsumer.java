package com.logiflow.delivery.consumer;

import com.logiflow.delivery.config.RabbitMQConfig;
import com.logiflow.delivery.event.OrderDispatchedEvent;
import com.logiflow.delivery.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderDispatchedConsumer {

    private final DeliveryService deliveryService;

    @RabbitListener(queues = RabbitMQConfig.ORDER_DISPATCHED_QUEUE)
    public void handleOrderDispatched(OrderDispatchedEvent event) {
        log.info("Received OrderDispatchedEvent for order ID: {}, orderNumber: {}",
                event.getOrderId(), event.getOrderNumber());
        try {
            deliveryService.createDeliveryFromDispatched(event);
        } catch (Exception ex) {
            log.error("Failed to process OrderDispatchedEvent for order: {}", event.getOrderNumber(), ex);
            throw ex;
        }
    }
}
