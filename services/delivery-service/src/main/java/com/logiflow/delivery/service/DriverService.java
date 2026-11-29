package com.logiflow.delivery.service;

import com.logiflow.delivery.dto.CreateDriverRequest;
import com.logiflow.delivery.dto.DriverResponse;
import com.logiflow.delivery.entity.Driver;
import com.logiflow.delivery.exception.DriverLicenseAlreadyExistsException;
import com.logiflow.delivery.exception.DriverNotFoundException;
import com.logiflow.delivery.repository.DriverRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DriverService {

    private final DriverRepository driverRepository;

    @Transactional
    public DriverResponse createDriver(CreateDriverRequest request) {
        log.info("Registering new driver with license number: {}", request.getLicenseNumber());

        if (driverRepository.existsByLicenseNumber(request.getLicenseNumber())) {
            throw new DriverLicenseAlreadyExistsException("Driver with license number '" + request.getLicenseNumber() + "' already exists");
        }

        Driver driver = Driver.builder()
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .licenseNumber(request.getLicenseNumber())
                .vehicleNumber(request.getVehicleNumber())
                .vehicleType(request.getVehicleType())
                .available(request.getAvailable() != null ? request.getAvailable() : true)
                .build();

        Driver saved = driverRepository.save(driver);
        log.info("Driver registered successfully with ID: {}, name: {}", saved.getId(), saved.getFullName());
        return mapToDriverResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> getAllDrivers(Boolean available) {
        List<Driver> drivers = (available != null)
                ? driverRepository.findByAvailable(available)
                : driverRepository.findAll();

        return drivers.stream()
                .map(this::mapToDriverResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DriverResponse getDriverById(Long id) {
        Driver driver = driverRepository.findById(id)
                .orElseThrow(() -> new DriverNotFoundException("Driver not found with id: " + id));
        return mapToDriverResponse(driver);
    }

    @Transactional
    public DriverResponse updateDriverAvailability(Long id, boolean available) {
        log.info("Updating availability for driver ID: {} to {}", id, available);

        Driver driver = driverRepository.findById(id)
                .orElseThrow(() -> new DriverNotFoundException("Driver not found with id: " + id));

        driver.setAvailable(available);
        Driver updated = driverRepository.save(driver);
        log.info("Driver ID: {} availability set to {}", id, available);
        return mapToDriverResponse(updated);
    }

    public DriverResponse mapToDriverResponse(Driver driver) {
        return DriverResponse.builder()
                .id(driver.getId())
                .fullName(driver.getFullName())
                .phone(driver.getPhone())
                .licenseNumber(driver.getLicenseNumber())
                .vehicleNumber(driver.getVehicleNumber())
                .vehicleType(driver.getVehicleType())
                .available(driver.isAvailable())
                .createdAt(driver.getCreatedAt())
                .updatedAt(driver.getUpdatedAt())
                .build();
    }
}
