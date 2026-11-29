package com.logiflow.warehouse.consumer;

import com.logiflow.warehouse.event.OrderCreatedEvent;
import com.logiflow.warehouse.service.WarehouseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderCreatedConsumerTest {

    @Mock
    private WarehouseService warehouseService;

    @InjectMocks
    private OrderCreatedConsumer consumer;

    @Test
    @DisplayName("Should invoke warehouseService.createTaskFromOrderCreated when OrderCreatedEvent received")
    void testHandleOrderCreated() {
        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(123L)
                .orderNumber("ORD-1234")
                .customerId(1L)
                .shippingAddress("123 Street")
                .totalAmount(new BigDecimal("100.00"))
                .createdAt(LocalDateTime.now())
                .build();

        consumer.handleOrderCreated(event);

        verify(warehouseService, times(1)).createTaskFromOrderCreated(event);
    }
}
