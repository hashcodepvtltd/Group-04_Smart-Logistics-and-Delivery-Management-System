package com.logiflow.inventory.service;

import com.logiflow.inventory.entity.Inventory;
import com.logiflow.inventory.entity.StockMovement;
import com.logiflow.inventory.exception.InsufficientStockException;
import com.logiflow.inventory.exception.InventoryNotFoundException;
import com.logiflow.inventory.repository.InventoryRepository;
import com.logiflow.inventory.repository.StockMovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Inventory sampleInventory;

    @BeforeEach
    void setUp() {
        sampleInventory = Inventory.builder()
                .id(1L)
                .productId("SKU-BOX-100")
                .totalQuantity(100)
                .availableQuantity(80)
                .reservedQuantity(20)
                .warehouseLocation("Warehouse-A1")
                .build();
    }

    @Test
    @DisplayName("addStock: Should update existing inventory and create StockMovement")
    void addStock_ExistingProduct_Success() {
        when(inventoryRepository.findByProductId("SKU-BOX-100")).thenReturn(Optional.of(sampleInventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

        Inventory result = inventoryService.addStock("SKU-BOX-100", 50, "Warehouse-A2");

        assertNotNull(result);
        assertEquals(150, result.getTotalQuantity());
        assertEquals(130, result.getAvailableQuantity());
        assertEquals(20, result.getReservedQuantity());
        assertEquals("Warehouse-A2", result.getWarehouseLocation());

        verify(stockMovementRepository, times(1)).save(any(StockMovement.class));
    }

    @Test
    @DisplayName("addStock: Should create new inventory record when product does not exist")
    void addStock_NewProduct_Success() {
        when(inventoryRepository.findByProductId("SKU-NEW-01")).thenReturn(Optional.empty());
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

        Inventory result = inventoryService.addStock("SKU-NEW-01", 30, "Warehouse-B1");

        assertNotNull(result);
        assertEquals(30, result.getTotalQuantity());
        assertEquals(30, result.getAvailableQuantity());
        assertEquals(0, result.getReservedQuantity());
        assertEquals("Warehouse-B1", result.getWarehouseLocation());

        verify(stockMovementRepository, times(1)).save(any(StockMovement.class));
    }

    @Test
    @DisplayName("checkStockAvailability: Returns true when required quantity is available")
    void checkStockAvailability_Sufficient_ReturnsTrue() {
        when(inventoryRepository.findByProductId("SKU-BOX-100")).thenReturn(Optional.of(sampleInventory));

        boolean available = inventoryService.checkStockAvailability("SKU-BOX-100", 50);

        assertTrue(available);
    }

    @Test
    @DisplayName("checkStockAvailability: Returns false when required quantity exceeds available")
    void checkStockAvailability_Insufficient_ReturnsFalse() {
        when(inventoryRepository.findByProductId("SKU-BOX-100")).thenReturn(Optional.of(sampleInventory));

        boolean available = inventoryService.checkStockAvailability("SKU-BOX-100", 90);

        assertFalse(available);
    }

    @Test
    @DisplayName("reserveStock: Deducts available quantity, increases reserved, and logs movement")
    void reserveStock_Success() {
        when(inventoryRepository.findByProductId("SKU-BOX-100")).thenReturn(Optional.of(sampleInventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

        Inventory reserved = inventoryService.reserveStock("SKU-BOX-100", 30, "ORD-9876");

        assertEquals(50, reserved.getAvailableQuantity());
        assertEquals(50, reserved.getReservedQuantity());
        assertEquals(100, reserved.getTotalQuantity());

        verify(stockMovementRepository, times(1)).save(argThat(movement ->
                movement.getMovementType().equals("RESERVE") &&
                movement.getQuantityChanged() == 30 &&
                movement.getReferenceOrderId().equals("ORD-9876")
        ));
    }

    @Test
    @DisplayName("reserveStock: Throws InsufficientStockException when available quantity is too low")
    void reserveStock_InsufficientStock_ThrowsException() {
        when(inventoryRepository.findByProductId("SKU-BOX-100")).thenReturn(Optional.of(sampleInventory));

        assertThrows(InsufficientStockException.class, () ->
                inventoryService.reserveStock("SKU-BOX-100", 150, "ORD-9876"));

        verify(inventoryRepository, never()).save(any(Inventory.class));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    @DisplayName("reserveStock: Throws InventoryNotFoundException when product is not in inventory")
    void reserveStock_NotFound_ThrowsException() {
        when(inventoryRepository.findByProductId("SKU-NOT-FOUND")).thenReturn(Optional.empty());

        assertThrows(InventoryNotFoundException.class, () ->
                inventoryService.reserveStock("SKU-NOT-FOUND", 10, "ORD-9876"));
    }
}

