package com.logiflow.tracking.controller;

import com.logiflow.tracking.dto.AddCheckpointRequest;
import com.logiflow.tracking.dto.ShipmentTrackingResponse;
import com.logiflow.tracking.dto.UpdateEtaRequest;
import com.logiflow.tracking.service.TrackingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tracking")
@RequiredArgsConstructor
public class TrackingController {

    private final TrackingService trackingService;

    @GetMapping("/{trackingNumber}")
    public ResponseEntity<ShipmentTrackingResponse> getTrackingByTrackingNumber(
            @PathVariable String trackingNumber) {
        return ResponseEntity.ok(trackingService.getTrackingByTrackingNumber(trackingNumber));
    }

    @GetMapping("/order/{orderNumber}")
    public ResponseEntity<ShipmentTrackingResponse> getTrackingByOrderNumber(
            @PathVariable String orderNumber) {
        return ResponseEntity.ok(trackingService.getTrackingByOrderNumber(orderNumber));
    }

    @PostMapping(value = "/{trackingNumber}/checkpoints", consumes = {"application/json", "*/*"})
    public ResponseEntity<ShipmentTrackingResponse> addCheckpoint(
            @PathVariable String trackingNumber,
            @Valid @RequestBody AddCheckpointRequest request) {
        return ResponseEntity.ok(trackingService.addCheckpoint(trackingNumber, request));
    }

    @PatchMapping(value = "/{trackingNumber}/eta", consumes = {"application/json", "*/*"})
    public ResponseEntity<ShipmentTrackingResponse> updateEta(
            @PathVariable String trackingNumber,
            @Valid @RequestBody UpdateEtaRequest request) {
        return ResponseEntity.ok(trackingService.updateEta(trackingNumber, request.getEstimatedDeliveryTime()));
    }
}
