package com.logiflow.tracking.consumer;

import com.logiflow.tracking.config.RabbitMQConfig;
import com.logiflow.tracking.event.DeliveryStatusUpdatedEvent;
import com.logiflow.tracking.service.TrackingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeliveryStatusConsumer {

    private final TrackingService trackingService;

    @RabbitListener(queues = RabbitMQConfig.DELIVERY_STATUS_QUEUE)
    public void handleDeliveryStatusUpdated(DeliveryStatusUpdatedEvent event) {
        log.info("Received DeliveryStatusUpdatedEvent for tracking: {}, status: {}",
                event.getTrackingNumber(), event.getStatus());
        try {
            trackingService.processDeliveryStatusUpdated(event);
        } catch (Exception ex) {
            log.error("Failed to process DeliveryStatusUpdatedEvent for tracking: {}", event.getTrackingNumber(), ex);
            throw ex;
        }
    }
}
