package com.logiflow.order.service;

import com.logiflow.order.config.RabbitMQConfig;
import com.logiflow.order.dto.CreateOrderItemRequest;
import com.logiflow.order.dto.CreateOrderRequest;
import com.logiflow.order.dto.OrderResponse;
import com.logiflow.order.entity.Order;
import com.logiflow.order.entity.OrderItem;
import com.logiflow.order.entity.OrderStatus;
import com.logiflow.order.event.OrderCancelledEvent;
import com.logiflow.order.event.OrderCreatedEvent;
import com.logiflow.order.exception.InvalidOrderStateException;
import com.logiflow.order.exception.OrderNotFoundException;
import com.logiflow.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private OrderService orderService;

    private Order sampleOrder;
    private OrderItem sampleItem;

    @BeforeEach
    void setUp() {
        sampleItem = OrderItem.builder()
                .id(1L)
                .productSku("SKU-LOGI-001")
                .productName("Heavy Duty Pallet")
                .quantity(2)
                .unitPrice(new BigDecimal("150.00"))
                .subtotal(new BigDecimal("300.00"))
                .build();

        sampleOrder = Order.builder()
                .id(1L)
                .orderNumber("ORD-123456789-ABCD")
                .customerId(10L)
                .shippingAddress("123 Logistics Way, Dallas, TX")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("300.00"))
                .items(new ArrayList<>(List.of(sampleItem)))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sampleItem.setOrder(sampleOrder);
    }

    @Test
    @DisplayName("Should create order successfully, calculate totals, and publish OrderCreatedEvent")
    void testCreateOrder_Success() {
        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(10L)
                .shippingAddress("123 Logistics Way, Dallas, TX")
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productSku("SKU-LOGI-001")
                                .productName("Heavy Duty Pallet")
                                .quantity(2)
                                .unitPrice(new BigDecimal("150.00"))
                                .build()
                ))
                .build();

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(1L);
            o.setCreatedAt(LocalDateTime.now());
            o.setUpdatedAt(LocalDateTime.now());
            return o;
        });

        OrderResponse response = orderService.createOrder(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(10L, response.getCustomerId());
        assertEquals("123 Logistics Way, Dallas, TX", response.getShippingAddress());
        assertEquals(OrderStatus.PENDING, response.getStatus());
        assertEquals(new BigDecimal("300.00"), response.getTotalAmount());
        assertEquals(1, response.getItems().size());
        assertTrue(response.getOrderNumber().startsWith("ORD-"));

        verify(orderRepository, times(1)).save(any(Order.class));
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_ORDER_CREATED),
                any(OrderCreatedEvent.class)
        );
    }

    @Test
    @DisplayName("Should calculate total amount accurately across multiple order items")
    void testCreateOrder_MultipleItemsTotalCalculation() {
        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(20L)
                .shippingAddress("456 Industrial Blvd, Chicago, IL")
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productSku("SKU-A")
                                .productName("Item A")
                                .quantity(3)
                                .unitPrice(new BigDecimal("10.00"))
                                .build(),
                        CreateOrderItemRequest.builder()
                                .productSku("SKU-B")
                                .productName("Item B")
                                .quantity(2)
                                .unitPrice(new BigDecimal("25.50"))
                                .build()
                ))
                .build();

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.createOrder(request);

        assertNotNull(response);
        // 3 * 10.00 + 2 * 25.50 = 30.00 + 51.00 = 81.00
        assertEquals(new BigDecimal("81.00"), response.getTotalAmount());
        assertEquals(2, response.getItems().size());
    }

    @Test
    @DisplayName("Should return all orders")
    void testGetAllOrders() {
        when(orderRepository.findAll()).thenReturn(List.of(sampleOrder));

        List<OrderResponse> result = orderService.getAllOrders();

        assertEquals(1, result.size());
        assertEquals(sampleOrder.getOrderNumber(), result.get(0).getOrderNumber());
        verify(orderRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should return order by ID when found")
    void testGetOrderById_Success() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        OrderResponse response = orderService.getOrderById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("ORD-123456789-ABCD", response.getOrderNumber());
    }

    @Test
    @DisplayName("Should throw OrderNotFoundException when order ID does not exist")
    void testGetOrderById_NotFound() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> orderService.getOrderById(999L));
    }

    @Test
    @DisplayName("Should return order by orderNumber when found")
    void testGetOrderByOrderNumber_Success() {
        when(orderRepository.findByOrderNumber("ORD-123456789-ABCD")).thenReturn(Optional.of(sampleOrder));

        OrderResponse response = orderService.getOrderByOrderNumber("ORD-123456789-ABCD");

        assertNotNull(response);
        assertEquals("ORD-123456789-ABCD", response.getOrderNumber());
    }

    @Test
    @DisplayName("Should throw OrderNotFoundException when orderNumber does not exist")
    void testGetOrderByOrderNumber_NotFound() {
        when(orderRepository.findByOrderNumber("ORD-NON-EXISTENT")).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> orderService.getOrderByOrderNumber("ORD-NON-EXISTENT"));
    }

    @Test
    @DisplayName("Should return orders by customer ID")
    void testGetOrdersByCustomerId() {
        when(orderRepository.findByCustomerId(10L)).thenReturn(List.of(sampleOrder));

        List<OrderResponse> result = orderService.getOrdersByCustomerId(10L);

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getCustomerId());
    }

    @Test
    @DisplayName("Should return orders by status")
    void testGetOrdersByStatus() {
        when(orderRepository.findByStatus(OrderStatus.PENDING)).thenReturn(List.of(sampleOrder));

        List<OrderResponse> result = orderService.getOrdersByStatus(OrderStatus.PENDING);

        assertEquals(1, result.size());
        assertEquals(OrderStatus.PENDING, result.get(0).getStatus());
    }

    @Test
    @DisplayName("Should update order status successfully")
    void testUpdateOrderStatus_Success() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.updateOrderStatus(1L, OrderStatus.CONFIRMED);

        assertEquals(OrderStatus.CONFIRMED, response.getStatus());
        verify(orderRepository, times(1)).save(sampleOrder);
    }

    @Test
    @DisplayName("Should throw InvalidOrderStateException when updating a cancelled order")
    void testUpdateOrderStatus_CancelledOrder_ThrowsException() {
        sampleOrder.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        assertThrows(InvalidOrderStateException.class, () -> orderService.updateOrderStatus(1L, OrderStatus.CONFIRMED));
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw InvalidOrderStateException when updating an already delivered order")
    void testUpdateOrderStatus_DeliveredOrder_ThrowsException() {
        sampleOrder.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        assertThrows(InvalidOrderStateException.class, () -> orderService.updateOrderStatus(1L, OrderStatus.CONFIRMED));
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should cancel order and publish OrderCancelledEvent")
    void testCancelOrder_Success() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.cancelOrder(1L, "Customer changed mind");

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
        verify(orderRepository, times(1)).save(sampleOrder);

        ArgumentCaptor<OrderCancelledEvent> eventCaptor = ArgumentCaptor.forClass(OrderCancelledEvent.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_ORDER_CANCELLED),
                eventCaptor.capture()
        );

        OrderCancelledEvent captured = eventCaptor.getValue();
        assertEquals(1L, captured.getOrderId());
        assertEquals("ORD-123456789-ABCD", captured.getOrderNumber());
        assertEquals("Customer changed mind", captured.getReason());
    }

    @Test
    @DisplayName("Should throw InvalidOrderStateException when cancelling already cancelled order")
    void testCancelOrder_AlreadyCancelled() {
        sampleOrder.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        assertThrows(InvalidOrderStateException.class, () -> orderService.cancelOrder(1L, "Duplicate"));
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    @DisplayName("Should throw InvalidOrderStateException when cancelling shipped order")
    void testCancelOrder_AlreadyShipped() {
        sampleOrder.setStatus(OrderStatus.SHIPPED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        assertThrows(InvalidOrderStateException.class, () -> orderService.cancelOrder(1L, "Too late"));
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    @DisplayName("Should throw InvalidOrderStateException when cancelling delivered order")
    void testCancelOrder_AlreadyDelivered() {
        sampleOrder.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        assertThrows(InvalidOrderStateException.class, () -> orderService.cancelOrder(1L, "Already received"));
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }
}
