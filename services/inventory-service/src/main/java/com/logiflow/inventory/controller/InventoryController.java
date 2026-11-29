package com.logiflow.inventory.controller;

import com.logiflow.inventory.dto.AddStockRequest;
import com.logiflow.inventory.dto.ReserveStockRequest;
import com.logiflow.inventory.dto.StockAvailabilityResponse;
import com.logiflow.inventory.entity.Inventory;
import com.logiflow.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Slf4j
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping({"", "/add"})
    public ResponseEntity<Inventory> addStock(@RequestBody AddStockRequest request) {
        log.info("REST request to add stock for product: {}, qty: {}", request.getProductId(), request.getQuantity());
        Inventory updated = inventoryService.addStock(request.getProductId(), request.getQuantity(), request.getLocation());
        return ResponseEntity.status(HttpStatus.CREATED).body(updated);
    }

    @GetMapping("/check")
    public ResponseEntity<StockAvailabilityResponse> checkAvailability(
            @RequestParam String productId,
            @RequestParam Integer requiredQuantity) {
        log.info("REST request to check availability for product: {}, qty: {}", productId, requiredQuantity);
        boolean available = inventoryService.checkStockAvailability(productId, requiredQuantity);
        Integer currentAvailable = null;
        try {
            currentAvailable = inventoryService.getInventoryByProductId(productId).getAvailableQuantity();
        } catch (Exception ignored) {
            currentAvailable = 0;
        }

        StockAvailabilityResponse response = StockAvailabilityResponse.builder()
                .productId(productId)
                .requiredQuantity(requiredQuantity)
                .available(available)
                .availableQuantity(currentAvailable)
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/reserve")
    public ResponseEntity<Inventory> reserveStock(@RequestBody ReserveStockRequest request) {
        log.info("REST request to reserve stock for product: {}, qty: {}, order: {}",
                request.getProductId(), request.getRequiredQuantity(), request.getOrderId());
        Inventory reserved = inventoryService.reserveStock(
                request.getProductId(),
                request.getRequiredQuantity(),
                request.getOrderId()
        );
        return ResponseEntity.ok(reserved);
    }

    @GetMapping("/{productId}")
    public ResponseEntity<Inventory> getInventoryByProductId(@PathVariable String productId) {
        log.info("REST request to fetch inventory details for product: {}", productId);
        Inventory inventory = inventoryService.getInventoryByProductId(productId);
        return ResponseEntity.ok(inventory);
    }

    @GetMapping
    public ResponseEntity<List<Inventory>> getAllInventory() {
        log.info("REST request to list all inventory records");
        return ResponseEntity.ok(inventoryService.getAllInventory());
    }

    @GetMapping("/{productId}/movements")
    public ResponseEntity<List<com.logiflow.inventory.entity.StockMovement>> getStockMovements(@PathVariable String productId) {
        log.info("REST request to get stock movements for product: {}", productId);
        return ResponseEntity.ok(inventoryService.getMovementsByProductId(productId));
    }
}
