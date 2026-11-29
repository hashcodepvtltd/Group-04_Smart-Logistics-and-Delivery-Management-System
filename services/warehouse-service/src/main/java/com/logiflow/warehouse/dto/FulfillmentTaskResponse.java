package com.logiflow.warehouse.dto;

import com.logiflow.warehouse.entity.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FulfillmentTaskResponse {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private Long warehouseId;
    private TaskStatus status;
    private String assignedStaff;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
