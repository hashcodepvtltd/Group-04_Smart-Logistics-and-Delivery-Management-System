package com.logiflow.inventory.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddStockRequest {
    @JsonAlias({"sku", "productSku"})
    private String productId;

    @JsonAlias({"totalQuantity", "units", "amount"})
    private Integer quantity;

    @JsonAlias({"warehouseLocation", "warehouse"})
    private String location;
}
