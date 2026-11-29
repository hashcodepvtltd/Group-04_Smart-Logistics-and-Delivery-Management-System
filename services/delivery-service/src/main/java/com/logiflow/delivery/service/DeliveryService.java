package com.logiflow.delivery.service;

import com.logiflow.delivery.config.RabbitMQConfig;
import com.logiflow.delivery.dto.CreateDeliveryRequest;
import com.logiflow.delivery.dto.DeliveryResponse;
import com.logiflow.delivery.dto.UpdateDeliveryStatusRequest;
import com.logiflow.delivery.entity.Delivery;
import com.logiflow.delivery.entity.DeliveryStatus;
import com.logiflow.delivery.entity.Driver;
import com.logiflow.delivery.event.DeliveryStatusUpdatedEvent;
import com.logiflow.delivery.event.OrderDispatchedEvent;
import com.logiflow.delivery.exception.DeliveryNotFoundException;
import com.logiflow.delivery.exception.DriverNotAvailableException;
import com.logiflow.delivery.exception.DriverNotFoundException;
import com.logiflow.delivery.exception.InvalidDeliveryStateException;
import com.logiflow.delivery.repository.DeliveryRepository;
import com.logiflow.delivery.repository.DriverRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final DriverRepository driverRepository;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public DeliveryResponse createDeliveryFromDispatched(OrderDispatchedEvent event) {
        log.info("Creating delivery record for dispatched order ID: {}, orderNumber: {}",
                event.getOrderId(), event.getOrderNumber());

        String trackingNumber = generateTrackingNumber();

        Delivery delivery = Delivery.builder()
                .orderId(event.getOrderId())
                .orderNumber(event.getOrderNumber())
                .trackingNumber(trackingNumber)
                .status(DeliveryStatus.PENDING_ASSIGNMENT)
                .build();

        Delivery saved = deliveryRepository.save(delivery);
        log.info("Delivery record created with ID: {}, trackingNumber: {}", saved.getId(), saved.getTrackingNumber());
        publishDeliveryStatusUpdatedEvent(saved, "Warehouse Outbound Bay");
        return mapToDeliveryResponse(saved);
    }

    @Transactional
    public DeliveryResponse createDelivery(CreateDeliveryRequest request) {
        log.info("Creating manual delivery for order ID: {}, orderNumber: {}",
                request != null ? request.getOrderId() : null, request != null ? request.getOrderNumber() : null);

        String trackingNumber = generateTrackingNumber();

        Delivery delivery = Delivery.builder()
                .orderId(request != null && request.getOrderId() != null ? request.getOrderId() : 0L)
                .orderNumber(request != null && request.getOrderNumber() != null ? request.getOrderNumber() : "ORD-MANUAL")
                .trackingNumber(trackingNumber)
                .status(DeliveryStatus.PENDING_ASSIGNMENT)
                .notes(request != null ? request.getNotes() : null)
                .build();

        Delivery saved = deliveryRepository.save(delivery);
        log.info("Manual delivery record created with ID: {}, trackingNumber: {}", saved.getId(), saved.getTrackingNumber());
        String loc = request != null && request.getDestinationAddress() != null ? request.getDestinationAddress() : "Hub Dispatch";
        publishDeliveryStatusUpdatedEvent(saved, loc);
        return mapToDeliveryResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> getAllDeliveries(DeliveryStatus status, Long driverId) {
        List<Delivery> deliveries;
        if (status != null && driverId != null) {
            deliveries = deliveryRepository.findByStatusAndDriverId(status, driverId);
        } else if (status != null) {
            deliveries = deliveryRepository.findByStatus(status);
        } else if (driverId != null) {
            deliveries = deliveryRepository.findByDriverId(driverId);
        } else {
            deliveries = deliveryRepository.findAll();
        }

        return deliveries.stream()
                .map(this::mapToDeliveryResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryById(Long id) {
        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new DeliveryNotFoundException("Delivery not found with id: " + id));
        return mapToDeliveryResponse(delivery);
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryByTrackingNumber(String trackingNumber) {
        Delivery delivery = deliveryRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new DeliveryNotFoundException("Delivery not found with tracking number: " + trackingNumber));
        return mapToDeliveryResponse(delivery);
    }

    @Transactional
    public DeliveryResponse assignDriver(Long deliveryId, Long driverId) {
        log.info("Assigning driver ID: {} to delivery ID: {}", driverId, deliveryId);

        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new DeliveryNotFoundException("Delivery not found with id: " + deliveryId));

        if (delivery.getStatus() == DeliveryStatus.OUT_FOR_DELIVERY ||
                delivery.getStatus() == DeliveryStatus.DELIVERED ||
                delivery.getStatus() == DeliveryStatus.FAILED) {
            throw new InvalidDeliveryStateException("Cannot assign driver to delivery with status: " + delivery.getStatus());
        }

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new DriverNotFoundException("Driver not found with id: " + driverId));

        if (!driver.isAvailable()) {
            throw new DriverNotAvailableException("Driver with id " + driverId + " is currently unavailable");
        }

        delivery.setDriverId(driver.getId());
        delivery.setStatus(DeliveryStatus.ASSIGNED);
        delivery.setAssignedAt(LocalDateTime.now());

        Delivery updated = deliveryRepository.save(delivery);

        // Mark driver as occupied
        driver.setAvailable(false);
        driverRepository.save(driver);

        log.info("Delivery ID: {} assigned to driver: {}", updated.getId(), driver.getFullName());

        publishDeliveryStatusUpdatedEvent(updated, "Warehouse Dispatch Area");

        return mapToDeliveryResponse(updated);
    }

    @Transactional
    public DeliveryResponse updateDeliveryStatus(Long deliveryId, UpdateDeliveryStatusRequest request) {
        log.info("Updating delivery ID: {} status to {}", deliveryId, request.getStatus());

        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new DeliveryNotFoundException("Delivery not found with id: " + deliveryId));

        if (delivery.getStatus() == DeliveryStatus.DELIVERED) {
            throw new InvalidDeliveryStateException("Delivery is already DELIVERED and cannot be modified");
        }

        if (request.getStatus() == DeliveryStatus.OUT_FOR_DELIVERY && delivery.getDriverId() == null) {
            throw new InvalidDeliveryStateException("Cannot set OUT_FOR_DELIVERY without an assigned driver");
        }

        delivery.setStatus(request.getStatus());

        if (request.getProofOfDeliveryUrl() != null) {
            delivery.setProofOfDeliveryUrl(request.getProofOfDeliveryUrl());
        }
        if (request.getRecipientName() != null) {
            delivery.setRecipientName(request.getRecipientName());
        }
        if (request.getNotes() != null) {
            delivery.setNotes(request.getNotes());
        }

        if (request.getStatus() == DeliveryStatus.DELIVERED) {
            delivery.setDeliveredAt(LocalDateTime.now());
            releaseDriver(delivery.getDriverId());
        } else if (request.getStatus() == DeliveryStatus.FAILED) {
            releaseDriver(delivery.getDriverId());
        }

        Delivery updated = deliveryRepository.save(delivery);
        log.info("Delivery ID: {} status updated to {}", updated.getId(), updated.getStatus());

        publishDeliveryStatusUpdatedEvent(updated, request.getLocation());

        return mapToDeliveryResponse(updated);
    }

    private void releaseDriver(Long driverId) {
        if (driverId != null) {
            driverRepository.findById(driverId).ifPresent(driver -> {
                driver.setAvailable(true);
                driverRepository.save(driver);
                log.info("Driver ID: {} marked available again", driverId);
            });
        }
    }

    private void publishDeliveryStatusUpdatedEvent(Delivery delivery, String location) {
        try {
            DeliveryStatusUpdatedEvent event = DeliveryStatusUpdatedEvent.builder()
                    .deliveryId(delivery.getId())
                    .orderId(delivery.getOrderId())
                    .orderNumber(delivery.getOrderNumber())
                    .trackingNumber(delivery.getTrackingNumber())
                    .status(delivery.getStatus())
                    .location(location != null ? location : "In Transit")
                    .updatedAt(LocalDateTime.now())
                    .build();

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.ROUTING_KEY_DELIVERY_STATUS_UPDATED,
                    event
            );
            log.info("Published DeliveryStatusUpdatedEvent for trackingNumber: {}, status: {}",
                    delivery.getTrackingNumber(), delivery.getStatus());
        } catch (Exception ex) {
            log.error("Failed to publish DeliveryStatusUpdatedEvent for delivery ID: {}", delivery.getId(), ex);
        }
    }

    private String generateTrackingNumber() {
        return "TRK-2026-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public DeliveryResponse mapToDeliveryResponse(Delivery delivery) {
        return DeliveryResponse.builder()
                .id(delivery.getId())
                .orderId(delivery.getOrderId())
                .orderNumber(delivery.getOrderNumber())
                .trackingNumber(delivery.getTrackingNumber())
                .driverId(delivery.getDriverId())
                .status(delivery.getStatus())
                .proofOfDeliveryUrl(delivery.getProofOfDeliveryUrl())
                .recipientName(delivery.getRecipientName())
                .notes(delivery.getNotes())
                .assignedAt(delivery.getAssignedAt())
                .deliveredAt(delivery.getDeliveredAt())
                .createdAt(delivery.getCreatedAt())
                .updatedAt(delivery.getUpdatedAt())
                .build();
    }
}
