package com.logiflow.delivery.dto;

import com.logiflow.delivery.entity.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverResponse {
    private Long id;
    private String fullName;
    private String phone;
    private String licenseNumber;
    private String vehicleNumber;
    private VehicleType vehicleType;
    private boolean available;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
