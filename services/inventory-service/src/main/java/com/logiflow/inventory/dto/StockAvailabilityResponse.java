package com.logiflow.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockAvailabilityResponse {
    private String productId;
    private Integer requiredQuantity;
    private boolean available;
    private Integer availableQuantity;
}

