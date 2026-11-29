package com.logiflow.delivery.dto;

import com.logiflow.delivery.entity.DeliveryStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryResponse {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private String trackingNumber;
    private Long driverId;
    private DeliveryStatus status;
    private String proofOfDeliveryUrl;
    private String recipientName;
    private String notes;
    private LocalDateTime assignedAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
