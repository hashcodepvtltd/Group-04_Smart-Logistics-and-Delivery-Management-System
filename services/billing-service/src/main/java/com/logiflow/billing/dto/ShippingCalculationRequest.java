package com.logiflow.billing.dto;

import com.logiflow.billing.entity.ServiceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingCalculationRequest {

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0.01", message = "Weight must be greater than zero")
    private Double weightKg;

    @NotNull(message = "Distance is required")
    @DecimalMin(value = "0.1", message = "Distance must be greater than zero")
    private Double distanceKm;

    private Double lengthCm;
    private Double widthCm;
    private Double heightCm;

    @Builder.Default
    private ServiceType serviceType = ServiceType.STANDARD;
}
