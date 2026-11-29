package com.logiflow.billing.dto;

import com.logiflow.billing.entity.ServiceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingCalculationResponse {
    private Double actualWeightKg;
    private Double volumetricWeightKg;
    private Double chargeableWeightKg;
    private BigDecimal baseFee;
    private BigDecimal distanceFee;
    private BigDecimal serviceFee;
    private BigDecimal totalShippingFee;
    private ServiceType serviceType;
}
