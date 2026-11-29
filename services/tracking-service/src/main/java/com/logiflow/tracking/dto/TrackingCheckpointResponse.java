package com.logiflow.tracking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrackingCheckpointResponse {
    private Long id;
    private String status;
    private String location;
    private Double latitude;
    private Double longitude;
    private String description;
    private LocalDateTime timestamp;
}
