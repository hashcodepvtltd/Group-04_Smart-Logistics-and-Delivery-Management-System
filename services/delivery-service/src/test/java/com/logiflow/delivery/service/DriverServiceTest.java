package com.logiflow.delivery.service;

import com.logiflow.delivery.dto.CreateDriverRequest;
import com.logiflow.delivery.dto.DriverResponse;
import com.logiflow.delivery.entity.Driver;
import com.logiflow.delivery.entity.VehicleType;
import com.logiflow.delivery.exception.DriverLicenseAlreadyExistsException;
import com.logiflow.delivery.exception.DriverNotFoundException;
import com.logiflow.delivery.repository.DriverRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock
    private DriverRepository driverRepository;

    @InjectMocks
    private DriverService driverService;

    private Driver sampleDriver;

    @BeforeEach
    void setUp() {
        sampleDriver = Driver.builder()
                .id(1L)
                .fullName("Sunil Fernando")
                .phone("+94-77-1234567")
                .licenseNumber("B1234567")
                .vehicleNumber("WP-CAR-1234")
                .vehicleType(VehicleType.VAN)
                .available(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should create driver successfully")
    void testCreateDriver_Success() {
        CreateDriverRequest request = CreateDriverRequest.builder()
                .fullName("Sunil Fernando")
                .phone("+94-77-1234567")
                .licenseNumber("B1234567")
                .vehicleNumber("WP-CAR-1234")
                .vehicleType(VehicleType.VAN)
                .available(true)
                .build();

        when(driverRepository.existsByLicenseNumber("B1234567")).thenReturn(false);
        when(driverRepository.save(any(Driver.class))).thenAnswer(invocation -> {
            Driver d = invocation.getArgument(0);
            d.setId(1L);
            d.setCreatedAt(LocalDateTime.now());
            d.setUpdatedAt(LocalDateTime.now());
            return d;
        });

        DriverResponse response = driverService.createDriver(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Sunil Fernando", response.getFullName());
        assertEquals("B1234567", response.getLicenseNumber());
        assertTrue(response.isAvailable());
        verify(driverRepository, times(1)).save(any(Driver.class));
    }

    @Test
    @DisplayName("Should throw DriverLicenseAlreadyExistsException on duplicate license number")
    void testCreateDriver_DuplicateLicense() {
        CreateDriverRequest request = CreateDriverRequest.builder()
                .fullName("Duplicate Driver")
                .phone("+94-77-1234567")
                .licenseNumber("B1234567")
                .vehicleNumber("WP-CAR-1234")
                .vehicleType(VehicleType.VAN)
                .build();

        when(driverRepository.existsByLicenseNumber("B1234567")).thenReturn(true);

        assertThrows(DriverLicenseAlreadyExistsException.class, () -> driverService.createDriver(request));
        verify(driverRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should return all drivers")
    void testGetAllDrivers() {
        when(driverRepository.findAll()).thenReturn(List.of(sampleDriver));

        List<DriverResponse> result = driverService.getAllDrivers(null);

        assertEquals(1, result.size());
        assertEquals("Sunil Fernando", result.get(0).getFullName());
    }

    @Test
    @DisplayName("Should return driver by ID when found")
    void testGetDriverById_Success() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));

        DriverResponse response = driverService.getDriverById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Sunil Fernando", response.getFullName());
    }

    @Test
    @DisplayName("Should throw DriverNotFoundException when driver ID does not exist")
    void testGetDriverById_NotFound() {
        when(driverRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(DriverNotFoundException.class, () -> driverService.getDriverById(999L));
    }

    @Test
    @DisplayName("Should toggle driver availability successfully")
    void testUpdateDriverAvailability() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));
        when(driverRepository.save(any(Driver.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DriverResponse response = driverService.updateDriverAvailability(1L, false);

        assertFalse(response.isAvailable());
        verify(driverRepository, times(1)).save(sampleDriver);
    }
}
