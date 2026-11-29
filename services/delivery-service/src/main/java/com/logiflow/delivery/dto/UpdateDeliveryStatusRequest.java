package com.logiflow.delivery.dto;

import com.logiflow.delivery.entity.DeliveryStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateDeliveryStatusRequest {

    @NotNull(message = "Delivery status is required")
    private DeliveryStatus status;

    private String proofOfDeliveryUrl;
    private String recipientName;
    private String notes;
    private String location;
}
