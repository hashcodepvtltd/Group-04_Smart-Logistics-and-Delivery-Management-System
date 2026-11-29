package com.logiflow.inventory.service;

import com.logiflow.inventory.entity.Inventory;
import com.logiflow.inventory.entity.StockMovement;
import com.logiflow.inventory.exception.InsufficientStockException;
import com.logiflow.inventory.exception.InventoryNotFoundException;
import com.logiflow.inventory.repository.InventoryRepository;
import com.logiflow.inventory.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockMovementRepository stockMovementRepository;

    @Transactional
    public Inventory addStock(String productId, Integer quantity, String location) {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("Product ID cannot be null or empty");
        }
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("Quantity to add must be greater than zero");
        }

        log.info("Adding {} units to stock for product: {}, location: {}", quantity, productId, location);

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .map(existing -> {
                    existing.setTotalQuantity(existing.getTotalQuantity() + quantity);
                    existing.setAvailableQuantity(existing.getAvailableQuantity() + quantity);
                    if (location != null && !location.isBlank()) {
                        existing.setWarehouseLocation(location);
                    }
                    return existing;
                })
                .orElseGet(() -> Inventory.builder()
                        .productId(productId)
                        .totalQuantity(quantity)
                        .availableQuantity(quantity)
                        .reservedQuantity(0)
                        .warehouseLocation(location)
                        .build());

        Inventory saved = inventoryRepository.save(inventory);

        StockMovement movement = StockMovement.builder()
                .productId(productId)
                .quantityChanged(quantity)
                .movementType("ADD")
                .referenceOrderId(null)
                .build();
        stockMovementRepository.save(movement);

        log.info("Stock updated. Current available: {}, total: {}", saved.getAvailableQuantity(), saved.getTotalQuantity());
        return saved;
    }

    @Transactional(readOnly = true)
    public boolean checkStockAvailability(String productId, Integer requiredQuantity) {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("Product ID cannot be null or empty");
        }
        if (requiredQuantity == null || requiredQuantity <= 0) {
            throw new IllegalArgumentException("Required quantity must be greater than zero");
        }

        log.debug("Checking availability for product: {}, required: {}", productId, requiredQuantity);

        return inventoryRepository.findByProductId(productId)
                .map(inv -> inv.getAvailableQuantity() >= requiredQuantity)
                .orElse(false);
    }

    @Transactional
    public Inventory reserveStock(String productId, Integer requiredQuantity, String orderId) {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("Product ID cannot be null or empty");
        }
        if (requiredQuantity == null || requiredQuantity <= 0) {
            throw new IllegalArgumentException("Required reservation quantity must be greater than zero");
        }

        log.info("Attempting to reserve {} units for product: {}, orderId: {}", requiredQuantity, productId, orderId);

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new InventoryNotFoundException(productId));

        if (inventory.getAvailableQuantity() < requiredQuantity) {
            throw new InsufficientStockException(productId, requiredQuantity, inventory.getAvailableQuantity());
        }

        inventory.setAvailableQuantity(inventory.getAvailableQuantity() - requiredQuantity);
        inventory.setReservedQuantity(inventory.getReservedQuantity() + requiredQuantity);

        Inventory saved = inventoryRepository.save(inventory);

        StockMovement movement = StockMovement.builder()
                .productId(productId)
                .quantityChanged(requiredQuantity)
                .movementType("RESERVE")
                .referenceOrderId(orderId)
                .build();
        stockMovementRepository.save(movement);

        log.info("Stock reserved successfully for order {}. Remaining available: {}, Reserved: {}",
                orderId, saved.getAvailableQuantity(), saved.getReservedQuantity());
        return saved;
    }

    @Transactional(readOnly = true)
    public Inventory getInventoryByProductId(String productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new InventoryNotFoundException(productId));
    }

    @Transactional(readOnly = true)
    public List<Inventory> getAllInventory() {
        return inventoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<StockMovement> getMovementsByProductId(String productId) {
        return stockMovementRepository.findByProductId(productId);
    }
}

