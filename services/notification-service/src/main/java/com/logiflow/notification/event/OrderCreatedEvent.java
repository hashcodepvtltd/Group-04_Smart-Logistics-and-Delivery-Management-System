package com.logiflow.notification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderCreatedEvent implements Serializable {
    private Long orderId;
    private String orderNumber;
    private Long customerId;
    private String shippingAddress;
    private BigDecimal totalAmount;
    private LocalDateTime createdAt;
}
