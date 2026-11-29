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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final FulfillmentTaskRepository fulfillmentTaskRepository;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest request) {
        log.info("Creating warehouse with code: {}", request.getCode());

        if (warehouseRepository.existsByCode(request.getCode())) {
            throw new WarehouseCodeAlreadyExistsException("Warehouse with code '" + request.getCode() + "' already exists");
        }

        Warehouse warehouse = Warehouse.builder()
                .code(request.getCode())
                .name(request.getName())
                .city(request.getCity())
                .address(request.getAddress())
                .capacity(request.getCapacity())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        Warehouse saved = warehouseRepository.save(warehouse);
        log.info("Warehouse created successfully with ID: {}, code: {}", saved.getId(), saved.getCode());
        return mapToWarehouseResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> getAllWarehouses() {
        return warehouseRepository.findAll().stream()
                .map(this::mapToWarehouseResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouseById(Long id) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new WarehouseNotFoundException("Warehouse not found with id: " + id));
        return mapToWarehouseResponse(warehouse);
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouseByCode(String code) {
        Warehouse warehouse = warehouseRepository.findByCode(code)
                .orElseThrow(() -> new WarehouseNotFoundException("Warehouse not found with code: " + code));
        return mapToWarehouseResponse(warehouse);
    }

    @Transactional(readOnly = true)
    public List<FulfillmentTaskResponse> getTasks(TaskStatus status, Long warehouseId) {
        List<FulfillmentTask> tasks;
        if (status != null && warehouseId != null) {
            tasks = fulfillmentTaskRepository.findByWarehouseIdAndStatus(warehouseId, status);
        } else if (status != null) {
            tasks = fulfillmentTaskRepository.findByStatus(status);
        } else if (warehouseId != null) {
            tasks = fulfillmentTaskRepository.findByWarehouseId(warehouseId);
        } else {
            tasks = fulfillmentTaskRepository.findAll();
        }

        return tasks.stream()
                .map(this::mapToTaskResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FulfillmentTaskResponse getTaskById(Long taskId) {
        FulfillmentTask task = fulfillmentTaskRepository.findById(taskId)
                .orElseThrow(() -> new FulfillmentTaskNotFoundException("Fulfillment task not found with id: " + taskId));
        return mapToTaskResponse(task);
    }

    @Transactional
    public FulfillmentTaskResponse assignTask(AssignTaskRequest request) {
        log.info("Manually assigning order {} to warehouse {}", request.getOrderNumber(), request.getWarehouseId());

        Warehouse warehouse = warehouseRepository.findById(request.getWarehouseId())
                .orElseThrow(() -> new WarehouseNotFoundException("Warehouse not found with id: " + request.getWarehouseId()));

        FulfillmentTask task = FulfillmentTask.builder()
                .orderId(request.getOrderId())
                .orderNumber(request.getOrderNumber())
                .warehouseId(warehouse.getId())
                .status(TaskStatus.PENDING_PICK)
                .assignedStaff(request.getAssignedStaff())
                .build();

        FulfillmentTask saved = fulfillmentTaskRepository.save(task);
        log.info("Fulfillment task created with ID: {} for order: {}", saved.getId(), saved.getOrderNumber());
        return mapToTaskResponse(saved);
    }

    @Transactional
    public FulfillmentTaskResponse createTaskFromOrderCreated(OrderCreatedEvent event) {
        log.info("Processing OrderCreatedEvent for order ID: {}, orderNumber: {}", event.getOrderId(), event.getOrderNumber());

        Optional<Warehouse> defaultWarehouse = warehouseRepository.findFirstByActiveTrue();
        Long warehouseId = defaultWarehouse.map(Warehouse::getId).orElse(null);

        FulfillmentTask task = FulfillmentTask.builder()
                .orderId(event.getOrderId())
                .orderNumber(event.getOrderNumber())
                .warehouseId(warehouseId)
                .status(TaskStatus.PENDING_PICK)
                .build();

        FulfillmentTask saved = fulfillmentTaskRepository.save(task);
        log.info("Auto-generated fulfillment task ID: {} for order {} at warehouse ID: {}",
                saved.getId(), saved.getOrderNumber(), warehouseId);

        return mapToTaskResponse(saved);
    }

    @Transactional
    public FulfillmentTaskResponse updateTaskStatus(Long taskId, TaskStatus newStatus, String assignedStaff) {
        log.info("Updating task status for task ID: {} to {}", taskId, newStatus);

        FulfillmentTask task = fulfillmentTaskRepository.findById(taskId)
                .orElseThrow(() -> new FulfillmentTaskNotFoundException("Fulfillment task not found with id: " + taskId));

        if (task.getStatus() == TaskStatus.DISPATCHED) {
            throw new InvalidTaskStateException("Task is already DISPATCHED and cannot be modified");
        }

        if (newStatus.ordinal() < task.getStatus().ordinal()) {
            throw new InvalidTaskStateException("Cannot transition task backwards from " + task.getStatus() + " to " + newStatus);
        }

        task.setStatus(newStatus);
        if (assignedStaff != null && !assignedStaff.isBlank()) {
            task.setAssignedStaff(assignedStaff);
        }

        FulfillmentTask updated = fulfillmentTaskRepository.save(task);
        log.info("Task {} status advanced to {}", taskId, updated.getStatus());

        if (newStatus == TaskStatus.DISPATCHED) {
            publishOrderDispatchedEvent(updated);
        }

        return mapToTaskResponse(updated);
    }

    private void publishOrderDispatchedEvent(FulfillmentTask task) {
        try {
            OrderDispatchedEvent event = OrderDispatchedEvent.builder()
                    .orderId(task.getOrderId())
                    .orderNumber(task.getOrderNumber())
                    .warehouseId(task.getWarehouseId())
                    .dispatchedAt(LocalDateTime.now())
                    .build();

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.ROUTING_KEY_ORDER_DISPATCHED,
                    event
            );
            log.info("Published OrderDispatchedEvent for order: {} from warehouse: {}",
                    task.getOrderNumber(), task.getWarehouseId());
        } catch (Exception ex) {
            log.error("Failed to publish OrderDispatchedEvent for task ID: {}", task.getId(), ex);
        }
    }

    public WarehouseResponse mapToWarehouseResponse(Warehouse warehouse) {
        return WarehouseResponse.builder()
                .id(warehouse.getId())
                .code(warehouse.getCode())
                .name(warehouse.getName())
                .city(warehouse.getCity())
                .address(warehouse.getAddress())
                .capacity(warehouse.getCapacity())
                .active(warehouse.isActive())
                .createdAt(warehouse.getCreatedAt())
                .updatedAt(warehouse.getUpdatedAt())
                .build();
    }

    public FulfillmentTaskResponse mapToTaskResponse(FulfillmentTask task) {
        return FulfillmentTaskResponse.builder()
                .id(task.getId())
                .orderId(task.getOrderId())
                .orderNumber(task.getOrderNumber())
                .warehouseId(task.getWarehouseId())
                .status(task.getStatus())
                .assignedStaff(task.getAssignedStaff())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}
