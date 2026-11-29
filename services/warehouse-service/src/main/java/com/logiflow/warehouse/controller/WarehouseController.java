package com.logiflow.warehouse.controller;

import com.logiflow.warehouse.dto.*;
import com.logiflow.warehouse.entity.TaskStatus;
import com.logiflow.warehouse.service.WarehouseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    @PostMapping
    public ResponseEntity<WarehouseResponse> createWarehouse(@Valid @RequestBody CreateWarehouseRequest request) {
        WarehouseResponse response = warehouseService.createWarehouse(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<WarehouseResponse>> getAllWarehouses() {
        return ResponseEntity.ok(warehouseService.getAllWarehouses());
    }

    @GetMapping("/{id:[0-9]+}")
    public ResponseEntity<WarehouseResponse> getWarehouseById(@PathVariable Long id) {
        return ResponseEntity.ok(warehouseService.getWarehouseById(id));
    }

    @GetMapping("/tasks")
    public ResponseEntity<List<FulfillmentTaskResponse>> getTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) Long warehouseId) {
        return ResponseEntity.ok(warehouseService.getTasks(status, warehouseId));
    }

    @PostMapping("/tasks")
    public ResponseEntity<FulfillmentTaskResponse> assignTask(@Valid @RequestBody AssignTaskRequest request) {
        FulfillmentTaskResponse response = warehouseService.assignTask(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/tasks/{taskId:[0-9]+}/status")
    public ResponseEntity<FulfillmentTaskResponse> updateTaskStatus(
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskStatusRequest request) {
        FulfillmentTaskResponse response = warehouseService.updateTaskStatus(
                taskId, request.getStatus(), request.getAssignedStaff());
        return ResponseEntity.ok(response);
    }
}
