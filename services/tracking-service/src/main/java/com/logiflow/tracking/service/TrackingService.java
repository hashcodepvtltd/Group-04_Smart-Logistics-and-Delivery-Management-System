package com.logiflow.tracking.service;

import com.logiflow.tracking.dto.AddCheckpointRequest;
import com.logiflow.tracking.dto.ShipmentTrackingResponse;
import com.logiflow.tracking.dto.TrackingCheckpointResponse;
import com.logiflow.tracking.entity.ShipmentTracking;
import com.logiflow.tracking.entity.TrackingCheckpoint;
import com.logiflow.tracking.event.DeliveryStatusUpdatedEvent;
import com.logiflow.tracking.exception.TrackingNotFoundException;
import com.logiflow.tracking.repository.ShipmentTrackingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TrackingService {

    private final ShipmentTrackingRepository shipmentTrackingRepository;

    @Transactional(readOnly = true)
    public ShipmentTrackingResponse getTrackingByTrackingNumber(String trackingNumber) {
        ShipmentTracking tracking = shipmentTrackingRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new TrackingNotFoundException("Tracking record not found for tracking number: " + trackingNumber));
        return mapToResponse(tracking);
    }

    @Transactional(readOnly = true)
    public ShipmentTrackingResponse getTrackingByOrderNumber(String orderNumber) {
        ShipmentTracking tracking = shipmentTrackingRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new TrackingNotFoundException("Tracking record not found for order number: " + orderNumber));
        return mapToResponse(tracking);
    }

    @Transactional
    public ShipmentTrackingResponse addCheckpoint(String trackingNumber, AddCheckpointRequest request) {
        log.info("Adding manual checkpoint to tracking number: {}", trackingNumber);

        ShipmentTracking tracking = shipmentTrackingRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new TrackingNotFoundException("Tracking record not found for tracking number: " + trackingNumber));

        tracking.setCurrentStatus(request.getStatus());
        tracking.setCurrentLocation(request.getLocation());

        TrackingCheckpoint checkpoint = TrackingCheckpoint.builder()
                .status(request.getStatus())
                .location(request.getLocation())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .description(request.getDescription() != null ? request.getDescription() : "Checkpoint logged at " + request.getLocation())
                .timestamp(request.getTimestamp() != null ? request.getTimestamp() : LocalDateTime.now())
                .build();

        tracking.addCheckpoint(checkpoint);
        ShipmentTracking saved = shipmentTrackingRepository.save(tracking);
        log.info("Checkpoint added successfully for tracking number: {}", trackingNumber);

        return mapToResponse(saved);
    }

    @Transactional
    public ShipmentTrackingResponse updateEta(String trackingNumber, LocalDateTime eta) {
        log.info("Updating ETA for tracking number: {} to {}", trackingNumber, eta);

        ShipmentTracking tracking = shipmentTrackingRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new TrackingNotFoundException("Tracking record not found for tracking number: " + trackingNumber));

        tracking.setEstimatedDeliveryTime(eta);
        ShipmentTracking saved = shipmentTrackingRepository.save(tracking);
        return mapToResponse(saved);
    }

    @Transactional
    public ShipmentTrackingResponse processDeliveryStatusUpdated(DeliveryStatusUpdatedEvent event) {
        log.info("Processing DeliveryStatusUpdatedEvent for tracking: {}, status: {}",
                event.getTrackingNumber(), event.getStatus());

        ShipmentTracking tracking = shipmentTrackingRepository.findByTrackingNumber(event.getTrackingNumber())
                .orElseGet(() -> ShipmentTracking.builder()
                        .trackingNumber(event.getTrackingNumber())
                        .orderId(event.getOrderId())
                        .orderNumber(event.getOrderNumber())
                        .checkpoints(new ArrayList<>())
                        .build());

        if (event.getOrderId() != null) {
            tracking.setOrderId(event.getOrderId());
        }
        if (event.getOrderNumber() != null) {
            tracking.setOrderNumber(event.getOrderNumber());
        }

        tracking.setCurrentStatus(event.getStatus());
        if (event.getLocation() != null) {
            tracking.setCurrentLocation(event.getLocation());
        }

        TrackingCheckpoint checkpoint = TrackingCheckpoint.builder()
                .status(event.getStatus())
                .location(event.getLocation() != null ? event.getLocation() : "In Transit")
                .description("Delivery status transitioned to " + event.getStatus())
                .timestamp(event.getUpdatedAt() != null ? event.getUpdatedAt() : LocalDateTime.now())
                .build();

        tracking.addCheckpoint(checkpoint);
        ShipmentTracking saved = shipmentTrackingRepository.save(tracking);
        log.info("Updated tracking record ID: {} via event", saved.getId());

        return mapToResponse(saved);
    }

    public ShipmentTrackingResponse mapToResponse(ShipmentTracking tracking) {
        List<TrackingCheckpointResponse> checkpointResponses = tracking.getCheckpoints() != null
                ? tracking.getCheckpoints().stream()
                        .map(cp -> TrackingCheckpointResponse.builder()
                                .id(cp.getId())
                                .status(cp.getStatus())
                                .location(cp.getLocation())
                                .latitude(cp.getLatitude())
                                .longitude(cp.getLongitude())
                                .description(cp.getDescription())
                                .timestamp(cp.getTimestamp())
                                .build())
                        .collect(Collectors.toList())
                : new ArrayList<>();

        return ShipmentTrackingResponse.builder()
                .id(tracking.getId())
                .trackingNumber(tracking.getTrackingNumber())
                .orderId(tracking.getOrderId())
                .orderNumber(tracking.getOrderNumber())
                .currentStatus(tracking.getCurrentStatus())
                .currentLocation(tracking.getCurrentLocation())
                .estimatedDeliveryTime(tracking.getEstimatedDeliveryTime())
                .createdAt(tracking.getCreatedAt())
                .updatedAt(tracking.getUpdatedAt())
                .checkpoints(checkpointResponses)
                .build();
    }
}
