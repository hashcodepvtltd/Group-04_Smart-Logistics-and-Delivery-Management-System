package com.logiflow.warehouse.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDispatchedEvent implements Serializable {
    private Long orderId;
    private String orderNumber;
    private Long warehouseId;
    private LocalDateTime dispatchedAt;
}
