package com.logiflow.notification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class DeliveryStatusUpdatedEvent implements Serializable {
    private Long deliveryId;
    private Long orderId;
    private String orderNumber;
    private String trackingNumber;
    private String status;
    private String location;
    private LocalDateTime updatedAt;
}
