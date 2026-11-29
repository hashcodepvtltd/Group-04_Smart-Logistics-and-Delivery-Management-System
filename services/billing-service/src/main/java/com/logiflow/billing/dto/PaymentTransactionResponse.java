package com.logiflow.billing.dto;

import com.logiflow.billing.entity.PaymentMethod;
import com.logiflow.billing.entity.PaymentTransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentTransactionResponse {
    private Long id;
    private String transactionReference;
    private BigDecimal amount;
    private PaymentMethod paymentMethod;
    private PaymentTransactionStatus status;
    private Long collectedByDriverId;
    private LocalDateTime paidAt;
}
