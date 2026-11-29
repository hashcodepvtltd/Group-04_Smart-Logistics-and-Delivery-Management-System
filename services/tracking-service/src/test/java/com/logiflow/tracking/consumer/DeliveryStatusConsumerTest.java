package com.logiflow.tracking.consumer;

import com.logiflow.tracking.event.DeliveryStatusUpdatedEvent;
import com.logiflow.tracking.service.TrackingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryStatusConsumerTest {

    @Mock
    private TrackingService trackingService;

    @InjectMocks
    private DeliveryStatusConsumer consumer;

    @Test
    @DisplayName("Should invoke trackingService.processDeliveryStatusUpdated when DeliveryStatusUpdatedEvent is received")
    void testHandleDeliveryStatusUpdated() {
        DeliveryStatusUpdatedEvent event = DeliveryStatusUpdatedEvent.builder()
                .deliveryId(10L)
                .orderId(100L)
                .orderNumber("ORD-100")
                .trackingNumber("TRK-100")
                .status("OUT_FOR_DELIVERY")
                .location("Central Hub")
                .updatedAt(LocalDateTime.now())
                .build();

        consumer.handleDeliveryStatusUpdated(event);

        verify(trackingService, times(1)).processDeliveryStatusUpdated(event);
    }
}
