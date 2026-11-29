package com.logiflow.delivery.controller;

import com.logiflow.delivery.dto.CreateDriverRequest;
import com.logiflow.delivery.dto.DriverResponse;
import com.logiflow.delivery.dto.UpdateDriverAvailabilityRequest;
import com.logiflow.delivery.service.DriverService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
public class DriverController {

    private final DriverService driverService;

    @PostMapping
    public ResponseEntity<DriverResponse> registerDriver(@Valid @RequestBody CreateDriverRequest request) {
        DriverResponse response = driverService.createDriver(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<DriverResponse>> getAllDrivers(@RequestParam(required = false) Boolean available) {
        return ResponseEntity.ok(driverService.getAllDrivers(available));
    }

    @GetMapping("/{id:[0-9]+}")
    public ResponseEntity<DriverResponse> getDriverById(@PathVariable Long id) {
        return ResponseEntity.ok(driverService.getDriverById(id));
    }

    @PatchMapping("/{id:[0-9]+}/availability")
    public ResponseEntity<DriverResponse> updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDriverAvailabilityRequest request) {
        return ResponseEntity.ok(driverService.updateDriverAvailability(id, request.getAvailable()));
    }
}
