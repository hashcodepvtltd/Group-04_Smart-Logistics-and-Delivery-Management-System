package com.logiflow.delivery.controller;

import com.logiflow.delivery.dto.AssignDriverRequest;
import com.logiflow.delivery.dto.CreateDeliveryRequest;
import com.logiflow.delivery.dto.DeliveryResponse;
import com.logiflow.delivery.dto.UpdateDeliveryStatusRequest;
import com.logiflow.delivery.entity.DeliveryStatus;
import com.logiflow.delivery.service.DeliveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;

    @PostMapping
    public ResponseEntity<DeliveryResponse> createDelivery(@RequestBody(required = false) CreateDeliveryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deliveryService.createDelivery(request));
    }

    @GetMapping
    public ResponseEntity<List<DeliveryResponse>> getAllDeliveries(
            @RequestParam(required = false) DeliveryStatus status,
            @RequestParam(required = false) Long driverId) {
        return ResponseEntity.ok(deliveryService.getAllDeliveries(status, driverId));
    }

    @GetMapping("/{id:[0-9]+}")
    public ResponseEntity<DeliveryResponse> getDeliveryById(@PathVariable Long id) {
        return ResponseEntity.ok(deliveryService.getDeliveryById(id));
    }

    @GetMapping("/tracking/{trackingNumber}")
    public ResponseEntity<DeliveryResponse> getDeliveryByTrackingNumber(@PathVariable String trackingNumber) {
        return ResponseEntity.ok(deliveryService.getDeliveryByTrackingNumber(trackingNumber));
    }

    @RequestMapping(value = "/{id:[0-9]+}/assign", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<DeliveryResponse> assignDriver(
            @PathVariable Long id,
            @RequestBody(required = false) AssignDriverRequest request,
            @RequestParam(required = false) Long driverId) {
        Long targetDriverId = (request != null && request.getDriverId() != null) ? request.getDriverId() : driverId;
        if (targetDriverId == null) {
            throw new IllegalArgumentException("Driver ID is required for carrier assignment");
        }
        return ResponseEntity.ok(deliveryService.assignDriver(id, targetDriverId));
    }

    @PatchMapping("/{id:[0-9]+}/status")
    public ResponseEntity<DeliveryResponse> updateDeliveryStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDeliveryStatusRequest request) {
        return ResponseEntity.ok(deliveryService.updateDeliveryStatus(id, request));
    }
}
