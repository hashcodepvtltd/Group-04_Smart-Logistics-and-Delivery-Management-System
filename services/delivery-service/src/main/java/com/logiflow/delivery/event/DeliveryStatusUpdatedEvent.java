package com.logiflow.delivery.event;

import com.logiflow.delivery.entity.DeliveryStatus;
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
public class DeliveryStatusUpdatedEvent implements Serializable {
    private Long deliveryId;
    private Long orderId;
    private String orderNumber;
    private String trackingNumber;
    private DeliveryStatus status;
    private String location;
    private LocalDateTime updatedAt;
}
