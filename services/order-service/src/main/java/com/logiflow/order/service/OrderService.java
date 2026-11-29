package com.logiflow.order.service;

import com.logiflow.order.config.RabbitMQConfig;
import com.logiflow.order.dto.*;
import com.logiflow.order.entity.Order;
import com.logiflow.order.entity.OrderItem;
import com.logiflow.order.entity.OrderStatus;
import com.logiflow.order.event.OrderCancelledEvent;
import com.logiflow.order.event.OrderCreatedEvent;
import com.logiflow.order.event.OrderItemPayload;
import com.logiflow.order.exception.InvalidOrderStateException;
import com.logiflow.order.exception.OrderNotFoundException;
import com.logiflow.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${services.inventory.url:http://localhost:8083}")
    private String inventoryServiceUrl;

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public static class StockCheckResponse {
        private String productId;
        private Integer requiredQuantity;
        private Boolean available;
        private Integer availableQuantity;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order for customer: {}", request.getCustomerId());

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        // 1. Pre-validation: Check stock availability in inventory-service
        for (CreateOrderItemRequest itemRequest : request.getItems()) {
            checkAndVerifyStock(itemRequest.getProductSku(), itemRequest.getQuantity());
        }

        String orderNumber = generateOrderNumber();

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .customerId(request.getCustomerId())
                .shippingAddress(request.getShippingAddress())
                .status(OrderStatus.PENDING)
                .items(new ArrayList<>())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CreateOrderItemRequest itemRequest : request.getItems()) {
            BigDecimal subtotal = itemRequest.getUnitPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem item = OrderItem.builder()
                    .productSku(itemRequest.getProductSku())
                    .productName(itemRequest.getProductName())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(itemRequest.getUnitPrice())
                    .subtotal(subtotal)
                    .build();

            order.addItem(item);
        }

        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);
        log.info("Order created successfully with ID: {}, orderNumber: {}", savedOrder.getId(), savedOrder.getOrderNumber());

        // 2. Reserve stock in inventory-service
        for (OrderItem item : savedOrder.getItems()) {
            reserveInventoryStock(item.getProductSku(), item.getQuantity(), savedOrder.getOrderNumber());
        }

        // 3. Publish OrderCreatedEvent to RabbitMQ
        publishOrderCreatedEvent(savedOrder);

        return mapToResponse(savedOrder);
    }

    private void checkAndVerifyStock(String productSku, Integer quantity) {
        try {
            RestClient restClient = RestClient.builder().baseUrl(inventoryServiceUrl).build();
            StockCheckResponse check = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/inventory/check")
                            .queryParam("productId", productSku)
                            .queryParam("requiredQuantity", quantity)
                            .build())
                    .retrieve()
                    .body(StockCheckResponse.class);

            if (check != null && Boolean.FALSE.equals(check.getAvailable())) {
                int available = check.getAvailableQuantity() != null ? check.getAvailableQuantity() : 0;
                throw new IllegalArgumentException(
                        String.format("Insufficient stock for product '%s'. Requested: %d, Available in warehouse: %d",
                                productSku, quantity, available));
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception ex) {
            log.warn("Stock check warning for product {}: {}", productSku, ex.getMessage());
            if (ex.getMessage() != null && ex.getMessage().contains("Insufficient stock")) {
                throw new IllegalArgumentException(ex.getMessage());
            }
        }
    }

    private void reserveInventoryStock(String productSku, Integer quantity, String orderNumber) {
        try {
            RestClient restClient = RestClient.builder().baseUrl(inventoryServiceUrl).build();
            Map<String, Object> req = Map.of(
                    "productId", productSku,
                    "requiredQuantity", quantity,
                    "orderId", orderNumber
            );
            restClient.post()
                    .uri("/api/inventory/reserve")
                    .body(req)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Reserved {} units of product {} for order {}", quantity, productSku, orderNumber);
        } catch (Exception ex) {
            log.warn("Failed to reserve inventory stock for product {}: {}", productSku, ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with id: " + id));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByOrderNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with order number: " + orderNumber));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByCustomerId(Long customerId) {
        return orderRepository.findByCustomerId(customerId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatus newStatus) {
        log.info("Updating order status for id: {} to {}", id, newStatus);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with id: " + id));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException("Cannot update status of a cancelled order");
        }
        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new InvalidOrderStateException("Cannot update status of an already delivered order");
        }

        order.setStatus(newStatus);
        Order updated = orderRepository.save(order);
        log.info("Order {} status updated to {}", updated.getOrderNumber(), updated.getStatus());
        return mapToResponse(updated);
    }

    @Transactional
    public OrderResponse cancelOrder(Long id, String reason) {
        log.info("Cancelling order with id: {}, reason: {}", id, reason);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with id: " + id));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException("Order is already cancelled");
        }
        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new InvalidOrderStateException("Cannot cancel order with status: " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order savedOrder = orderRepository.save(order);
        log.info("Order {} cancelled successfully", savedOrder.getOrderNumber());

        // Publish OrderCancelledEvent to RabbitMQ
        publishOrderCancelledEvent(savedOrder, reason);

        return mapToResponse(savedOrder);
    }

    private void publishOrderCreatedEvent(Order order) {
        try {
            List<OrderItemPayload> itemPayloads = order.getItems().stream()
                    .map(item -> OrderItemPayload.builder()
                            .productSku(item.getProductSku())
                            .productName(item.getProductName())
                            .quantity(item.getQuantity())
                            .unitPrice(item.getUnitPrice())
                            .subtotal(item.getSubtotal())
                            .build())
                    .collect(Collectors.toList());

            OrderCreatedEvent event = OrderCreatedEvent.builder()
                    .orderId(order.getId())
                    .orderNumber(order.getOrderNumber())
                    .customerId(order.getCustomerId())
                    .shippingAddress(order.getShippingAddress())
                    .totalAmount(order.getTotalAmount())
                    .items(itemPayloads)
                    .createdAt(order.getCreatedAt())
                    .build();

            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY_ORDER_CREATED, event);
            log.info("Published OrderCreatedEvent for orderNumber: {}", order.getOrderNumber());
        } catch (Exception ex) {
            log.error("Failed to publish OrderCreatedEvent for order: {}", order.getOrderNumber(), ex);
            // Non-blocking log or bubble depending on transaction semantics
        }
    }

    private void publishOrderCancelledEvent(Order order, String reason) {
        try {
            OrderCancelledEvent event = OrderCancelledEvent.builder()
                    .orderId(order.getId())
                    .orderNumber(order.getOrderNumber())
                    .customerId(order.getCustomerId())
                    .reason(reason != null ? reason : "Order cancelled by user")
                    .cancelledAt(LocalDateTime.now())
                    .build();

            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY_ORDER_CANCELLED, event);
            log.info("Published OrderCancelledEvent for orderNumber: {}", order.getOrderNumber());
        } catch (Exception ex) {
            log.error("Failed to publish OrderCancelledEvent for order: {}", order.getOrderNumber(), ex);
        }
    }

    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }

    public OrderResponse mapToResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems() != null
                ? order.getItems().stream().map(item -> OrderItemResponse.builder()
                        .id(item.getId())
                        .productSku(item.getProductSku())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList())
                : new ArrayList<>();

        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .customerId(order.getCustomerId())
                .shippingAddress(order.getShippingAddress())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .items(itemResponses)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
