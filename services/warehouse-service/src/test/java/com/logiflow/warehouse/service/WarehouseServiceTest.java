package com.logiflow.warehouse.service;

import com.logiflow.warehouse.config.RabbitMQConfig;
import com.logiflow.warehouse.dto.*;
import com.logiflow.warehouse.entity.FulfillmentTask;
import com.logiflow.warehouse.entity.TaskStatus;
import com.logiflow.warehouse.entity.Warehouse;
import com.logiflow.warehouse.event.OrderCreatedEvent;
import com.logiflow.warehouse.event.OrderDispatchedEvent;
import com.logiflow.warehouse.exception.FulfillmentTaskNotFoundException;
import com.logiflow.warehouse.exception.InvalidTaskStateException;
import com.logiflow.warehouse.exception.WarehouseCodeAlreadyExistsException;
import com.logiflow.warehouse.exception.WarehouseNotFoundException;
import com.logiflow.warehouse.repository.FulfillmentTaskRepository;
import com.logiflow.warehouse.repository.WarehouseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WarehouseServiceTest {

    @Mock
    private WarehouseRepository warehouseRepository;

    @Mock
    private FulfillmentTaskRepository fulfillmentTaskRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private WarehouseService warehouseService;

    private Warehouse sampleWarehouse;
    private FulfillmentTask sampleTask;

    @BeforeEach
    void setUp() {
        sampleWarehouse = Warehouse.builder()
                .id(1L)
                .code("WH-CMB-01")
                .name("Colombo Central Hub")
                .city("Colombo")
                .address("100 Logistics Way, Colombo 01")
                .capacity(50000)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sampleTask = FulfillmentTask.builder()
                .id(1L)
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .warehouseId(1L)
                .status(TaskStatus.PENDING_PICK)
                .assignedStaff("John Picker")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should create warehouse successfully")
    void testCreateWarehouse_Success() {
        CreateWarehouseRequest request = CreateWarehouseRequest.builder()
                .code("WH-CMB-01")
                .name("Colombo Central Hub")
                .city("Colombo")
                .address("100 Logistics Way, Colombo 01")
                .capacity(50000)
                .active(true)
                .build();

        when(warehouseRepository.existsByCode("WH-CMB-01")).thenReturn(false);
        when(warehouseRepository.save(any(Warehouse.class))).thenAnswer(invocation -> {
            Warehouse w = invocation.getArgument(0);
            w.setId(1L);
            w.setCreatedAt(LocalDateTime.now());
            w.setUpdatedAt(LocalDateTime.now());
            return w;
        });

        WarehouseResponse response = warehouseService.createWarehouse(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("WH-CMB-01", response.getCode());
        assertEquals("Colombo Central Hub", response.getName());
        assertEquals("Colombo", response.getCity());
        assertTrue(response.isActive());
        verify(warehouseRepository, times(1)).save(any(Warehouse.class));
    }

    @Test
    @DisplayName("Should throw WarehouseCodeAlreadyExistsException when code already exists")
    void testCreateWarehouse_DuplicateCode() {
        CreateWarehouseRequest request = CreateWarehouseRequest.builder()
                .code("WH-CMB-01")
                .name("Colombo Central Hub")
                .city("Colombo")
                .address("100 Logistics Way")
                .capacity(50000)
                .build();

        when(warehouseRepository.existsByCode("WH-CMB-01")).thenReturn(true);

        assertThrows(WarehouseCodeAlreadyExistsException.class, () -> warehouseService.createWarehouse(request));
        verify(warehouseRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should return all warehouses")
    void testGetAllWarehouses() {
        when(warehouseRepository.findAll()).thenReturn(List.of(sampleWarehouse));

        List<WarehouseResponse> result = warehouseService.getAllWarehouses();

        assertEquals(1, result.size());
        assertEquals("WH-CMB-01", result.get(0).getCode());
    }

    @Test
    @DisplayName("Should return warehouse by ID")
    void testGetWarehouseById_Success() {
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(sampleWarehouse));

        WarehouseResponse response = warehouseService.getWarehouseById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("WH-CMB-01", response.getCode());
    }

    @Test
    @DisplayName("Should throw WarehouseNotFoundException when ID does not exist")
    void testGetWarehouseById_NotFound() {
        when(warehouseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(WarehouseNotFoundException.class, () -> warehouseService.getWarehouseById(999L));
    }

    @Test
    @DisplayName("Should return warehouse by code")
    void testGetWarehouseByCode_Success() {
        when(warehouseRepository.findByCode("WH-CMB-01")).thenReturn(Optional.of(sampleWarehouse));

        WarehouseResponse response = warehouseService.getWarehouseByCode("WH-CMB-01");

        assertNotNull(response);
        assertEquals("WH-CMB-01", response.getCode());
    }

    @Test
    @DisplayName("Should manually assign fulfillment task to warehouse")
    void testAssignTask_Success() {
        AssignTaskRequest request = AssignTaskRequest.builder()
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .warehouseId(1L)
                .assignedStaff("John Staff")
                .build();

        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(sampleWarehouse));
        when(fulfillmentTaskRepository.save(any(FulfillmentTask.class))).thenAnswer(invocation -> {
            FulfillmentTask t = invocation.getArgument(0);
            t.setId(10L);
            t.setCreatedAt(LocalDateTime.now());
            t.setUpdatedAt(LocalDateTime.now());
            return t;
        });

        FulfillmentTaskResponse response = warehouseService.assignTask(request);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals(100L, response.getOrderId());
        assertEquals(1L, response.getWarehouseId());
        assertEquals(TaskStatus.PENDING_PICK, response.getStatus());
        assertEquals("John Staff", response.getAssignedStaff());
    }

    @Test
    @DisplayName("Should throw WarehouseNotFoundException when assigning task to non-existent warehouse")
    void testAssignTask_WarehouseNotFound() {
        AssignTaskRequest request = AssignTaskRequest.builder()
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .warehouseId(999L)
                .build();

        when(warehouseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(WarehouseNotFoundException.class, () -> warehouseService.assignTask(request));
        verify(fulfillmentTaskRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should auto-create fulfillment task from OrderCreatedEvent")
    void testCreateTaskFromOrderCreated() {
        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(200L)
                .orderNumber("ORD-20261119-200")
                .customerId(5L)
                .shippingAddress("45 Galle Road, Colombo")
                .totalAmount(new BigDecimal("250.00"))
                .createdAt(LocalDateTime.now())
                .build();

        when(warehouseRepository.findFirstByActiveTrue()).thenReturn(Optional.of(sampleWarehouse));
        when(fulfillmentTaskRepository.save(any(FulfillmentTask.class))).thenAnswer(invocation -> {
            FulfillmentTask t = invocation.getArgument(0);
            t.setId(20L);
            t.setCreatedAt(LocalDateTime.now());
            t.setUpdatedAt(LocalDateTime.now());
            return t;
        });

        FulfillmentTaskResponse response = warehouseService.createTaskFromOrderCreated(event);

        assertNotNull(response);
        assertEquals(20L, response.getId());
        assertEquals(200L, response.getOrderId());
        assertEquals("ORD-20261119-200", response.getOrderNumber());
        assertEquals(1L, response.getWarehouseId());
        assertEquals(TaskStatus.PENDING_PICK, response.getStatus());
    }

    @Test
    @DisplayName("Should update task status through valid forward progression")
    void testUpdateTaskStatus_Success() {
        when(fulfillmentTaskRepository.findById(1L)).thenReturn(Optional.of(sampleTask));
        when(fulfillmentTaskRepository.save(any(FulfillmentTask.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FulfillmentTaskResponse response = warehouseService.updateTaskStatus(1L, TaskStatus.PICKING, "Picker Dan");

        assertEquals(TaskStatus.PICKING, response.getStatus());
        assertEquals("Picker Dan", response.getAssignedStaff());
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    @DisplayName("Should publish OrderDispatchedEvent when status advances to DISPATCHED")
    void testUpdateTaskStatus_ToDispatched_PublishesEvent() {
        sampleTask.setStatus(TaskStatus.READY_FOR_DISPATCH);
        when(fulfillmentTaskRepository.findById(1L)).thenReturn(Optional.of(sampleTask));
        when(fulfillmentTaskRepository.save(any(FulfillmentTask.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FulfillmentTaskResponse response = warehouseService.updateTaskStatus(1L, TaskStatus.DISPATCHED, null);

        assertEquals(TaskStatus.DISPATCHED, response.getStatus());

        ArgumentCaptor<OrderDispatchedEvent> eventCaptor = ArgumentCaptor.forClass(OrderDispatchedEvent.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_ORDER_DISPATCHED),
                eventCaptor.capture()
        );

        OrderDispatchedEvent captured = eventCaptor.getValue();
        assertEquals(100L, captured.getOrderId());
        assertEquals("ORD-20261119-001", captured.getOrderNumber());
        assertEquals(1L, captured.getWarehouseId());
        assertNotNull(captured.getDispatchedAt());
    }

    @Test
    @DisplayName("Should throw InvalidTaskStateException when updating an already DISPATCHED task")
    void testUpdateTaskStatus_AlreadyDispatched() {
        sampleTask.setStatus(TaskStatus.DISPATCHED);
        when(fulfillmentTaskRepository.findById(1L)).thenReturn(Optional.of(sampleTask));

        assertThrows(InvalidTaskStateException.class, () ->
                warehouseService.updateTaskStatus(1L, TaskStatus.READY_FOR_DISPATCH, null));

        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    @DisplayName("Should throw InvalidTaskStateException when regressing task status backwards")
    void testUpdateTaskStatus_BackwardTransition() {
        sampleTask.setStatus(TaskStatus.PACKED);
        when(fulfillmentTaskRepository.findById(1L)).thenReturn(Optional.of(sampleTask));

        assertThrows(InvalidTaskStateException.class, () ->
                warehouseService.updateTaskStatus(1L, TaskStatus.PICKING, null));
    }

    @Test
    @DisplayName("Should filter tasks by status and warehouseId")
    void testGetTasks_Filtered() {
        when(fulfillmentTaskRepository.findByWarehouseIdAndStatus(1L, TaskStatus.PENDING_PICK))
                .thenReturn(List.of(sampleTask));

        List<FulfillmentTaskResponse> results = warehouseService.getTasks(TaskStatus.PENDING_PICK, 1L);

        assertEquals(1, results.size());
        assertEquals(TaskStatus.PENDING_PICK, results.get(0).getStatus());
    }
}
