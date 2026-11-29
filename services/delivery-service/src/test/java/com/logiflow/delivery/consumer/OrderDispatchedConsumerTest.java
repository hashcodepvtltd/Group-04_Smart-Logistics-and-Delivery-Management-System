package com.logiflow.delivery.consumer;

import com.logiflow.delivery.event.OrderDispatchedEvent;
import com.logiflow.delivery.service.DeliveryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderDispatchedConsumerTest {

    @Mock
    private DeliveryService deliveryService;

    @InjectMocks
    private OrderDispatchedConsumer consumer;

    @Test
    @DisplayName("Should invoke deliveryService.createDeliveryFromDispatched when OrderDispatchedEvent is received")
    void testHandleOrderDispatched() {
        OrderDispatchedEvent event = OrderDispatchedEvent.builder()
                .orderId(55L)
                .orderNumber("ORD-55")
                .warehouseId(2L)
                .dispatchedAt(LocalDateTime.now())
                .build();

        consumer.handleOrderDispatched(event);

        verify(deliveryService, times(1)).createDeliveryFromDispatched(event);
    }
}
