package com.logiflow.tracking.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.NotBlank;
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
public class AddCheckpointRequest {

    @NotBlank(message = "Status is required")
    private String status;

    @NotBlank(message = "Location is required")
    private String location;

    private Double latitude;

    private Double longitude;

    private String description;

    private LocalDateTime timestamp;

    @JsonSetter("timestamp")
    public void setTimestamp(Object value) {
        if (value == null) {
            this.timestamp = null;
            return;
        }
        if (value instanceof LocalDateTime ldt) {
            this.timestamp = ldt;
        } else {
            String str = value.toString().trim();
            try {
                this.timestamp = LocalDateTime.parse(str);
            } catch (Exception e1) {
                try {
                    this.timestamp = OffsetDateTime.parse(str).toLocalDateTime();
                } catch (Exception e2) {
                    try {
                        this.timestamp = Instant.parse(str).atZone(ZoneId.systemDefault()).toLocalDateTime();
                    } catch (Exception e3) {
                        throw new IllegalArgumentException("Cannot parse timestamp: " + str);
                    }
                }
            }
        }
    }
}
