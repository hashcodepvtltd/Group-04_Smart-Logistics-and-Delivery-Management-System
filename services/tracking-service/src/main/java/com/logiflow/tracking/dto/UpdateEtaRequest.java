package com.logiflow.tracking.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UpdateEtaRequest {

    @NotNull(message = "Estimated delivery time is required")
    private LocalDateTime estimatedDeliveryTime;

    @JsonSetter("estimatedDeliveryTime")
    public void setEstimatedDeliveryTime(Object value) {
        if (value == null) {
            this.estimatedDeliveryTime = null;
            return;
        }
        if (value instanceof LocalDateTime ldt) {
            this.estimatedDeliveryTime = ldt;
        } else {
            String str = value.toString().trim();
            try {
                this.estimatedDeliveryTime = LocalDateTime.parse(str);
            } catch (Exception e1) {
                try {
                    this.estimatedDeliveryTime = OffsetDateTime.parse(str).toLocalDateTime();
                } catch (Exception e2) {
                    try {
                        this.estimatedDeliveryTime = Instant.parse(str).atZone(ZoneId.systemDefault()).toLocalDateTime();
                    } catch (Exception e3) {
                        throw new IllegalArgumentException("Cannot parse estimatedDeliveryTime: " + str);
                    }
                }
            }
        }
    }
}
