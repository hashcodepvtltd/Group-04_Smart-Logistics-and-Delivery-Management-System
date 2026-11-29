package com.logiflow.delivery.service;

import com.logiflow.delivery.config.RabbitMQConfig;
import com.logiflow.delivery.dto.DeliveryResponse;
import com.logiflow.delivery.dto.UpdateDeliveryStatusRequest;
import com.logiflow.delivery.entity.Delivery;
import com.logiflow.delivery.entity.DeliveryStatus;
import com.logiflow.delivery.entity.Driver;
import com.logiflow.delivery.entity.VehicleType;
import com.logiflow.delivery.event.DeliveryStatusUpdatedEvent;
import com.logiflow.delivery.event.OrderDispatchedEvent;
import com.logiflow.delivery.exception.DeliveryNotFoundException;
import com.logiflow.delivery.exception.DriverNotAvailableException;
import com.logiflow.delivery.exception.DriverNotFoundException;
import com.logiflow.delivery.exception.InvalidDeliveryStateException;
import com.logiflow.delivery.repository.DeliveryRepository;
import com.logiflow.delivery.repository.DriverRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private DeliveryService deliveryService;

    private Delivery sampleDelivery;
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

        sampleDelivery = Delivery.builder()
                .id(1L)
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .trackingNumber("TRK-2026-ABCD1234")
                .status(DeliveryStatus.PENDING_ASSIGNMENT)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should auto-create delivery from OrderDispatchedEvent with tracking number")
    void testCreateDeliveryFromDispatched() {
        OrderDispatchedEvent event = OrderDispatchedEvent.builder()
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .warehouseId(1L)
                .dispatchedAt(LocalDateTime.now())
                .build();

        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(invocation -> {
            Delivery d = invocation.getArgument(0);
            d.setId(10L);
            d.setCreatedAt(LocalDateTime.now());
            d.setUpdatedAt(LocalDateTime.now());
            return d;
        });

        DeliveryResponse response = deliveryService.createDeliveryFromDispatched(event);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals(100L, response.getOrderId());
        assertEquals("ORD-20261119-001", response.getOrderNumber());
        assertTrue(response.getTrackingNumber().startsWith("TRK-2026-"));
        assertEquals(DeliveryStatus.PENDING_ASSIGNMENT, response.getStatus());
        verify(deliveryRepository, times(1)).save(any(Delivery.class));
    }

    @Test
    @DisplayName("Should return all deliveries")
    void testGetAllDeliveries() {
        when(deliveryRepository.findAll()).thenReturn(List.of(sampleDelivery));

        List<DeliveryResponse> result = deliveryService.getAllDeliveries(null, null);

        assertEquals(1, result.size());
        assertEquals("TRK-2026-ABCD1234", result.get(0).getTrackingNumber());
    }

    @Test
    @DisplayName("Should return delivery by ID")
    void testGetDeliveryById_Success() {
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));

        DeliveryResponse response = deliveryService.getDeliveryById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("TRK-2026-ABCD1234", response.getTrackingNumber());
    }

    @Test
    @DisplayName("Should throw DeliveryNotFoundException when ID does not exist")
    void testGetDeliveryById_NotFound() {
        when(deliveryRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(DeliveryNotFoundException.class, () -> deliveryService.getDeliveryById(999L));
    }

    @Test
    @DisplayName("Should assign available driver and publish DeliveryStatusUpdatedEvent")
    void testAssignDriver_Success() {
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeliveryResponse response = deliveryService.assignDriver(1L, 1L);

        assertEquals(DeliveryStatus.ASSIGNED, response.getStatus());
        assertEquals(1L, response.getDriverId());
        assertNotNull(response.getAssignedAt());
        assertFalse(sampleDriver.isAvailable());

        verify(driverRepository, times(1)).save(sampleDriver);
        verify(deliveryRepository, times(1)).save(sampleDelivery);

        ArgumentCaptor<DeliveryStatusUpdatedEvent> eventCaptor = ArgumentCaptor.forClass(DeliveryStatusUpdatedEvent.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_DELIVERY_STATUS_UPDATED),
                eventCaptor.capture()
        );

        DeliveryStatusUpdatedEvent captured = eventCaptor.getValue();
        assertEquals(1L, captured.getDeliveryId());
        assertEquals(DeliveryStatus.ASSIGNED, captured.getStatus());
    }

    @Test
    @DisplayName("Should throw DriverNotAvailableException when assigning occupied driver")
    void testAssignDriver_DriverNotAvailable() {
        sampleDriver.setAvailable(false);
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));

        assertThrows(DriverNotAvailableException.class, () -> deliveryService.assignDriver(1L, 1L));
        verify(deliveryRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw DriverNotFoundException when driver ID does not exist")
    void testAssignDriver_DriverNotFound() {
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));
        when(driverRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(DriverNotFoundException.class, () -> deliveryService.assignDriver(1L, 999L));
    }

    @Test
    @DisplayName("Should throw InvalidDeliveryStateException when assigning driver to delivered package")
    void testAssignDriver_AlreadyDelivered() {
        sampleDelivery.setStatus(DeliveryStatus.DELIVERED);
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));

        assertThrows(InvalidDeliveryStateException.class, () -> deliveryService.assignDriver(1L, 1L));
    }

    @Test
    @DisplayName("Should update status to OUT_FOR_DELIVERY and publish event")
    void testUpdateDeliveryStatus_OutForDelivery() {
        sampleDelivery.setStatus(DeliveryStatus.ASSIGNED);
        sampleDelivery.setDriverId(1L);

        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateDeliveryStatusRequest request = UpdateDeliveryStatusRequest.builder()
                .status(DeliveryStatus.OUT_FOR_DELIVERY)
                .location("Highway Route A1")
                .build();

        DeliveryResponse response = deliveryService.updateDeliveryStatus(1L, request);

        assertEquals(DeliveryStatus.OUT_FOR_DELIVERY, response.getStatus());

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_DELIVERY_STATUS_UPDATED),
                any(DeliveryStatusUpdatedEvent.class)
        );
    }

    @Test
    @DisplayName("Should update status to DELIVERED, record proof, release driver, and publish event")
    void testUpdateDeliveryStatus_Delivered() {
        sampleDelivery.setStatus(DeliveryStatus.OUT_FOR_DELIVERY);
        sampleDelivery.setDriverId(1L);
        sampleDriver.setAvailable(false);

        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateDeliveryStatusRequest request = UpdateDeliveryStatusRequest.builder()
                .status(DeliveryStatus.DELIVERED)
                .proofOfDeliveryUrl("https://s3.logiflow.io/pod/123.jpg")
                .recipientName("Alice Smith")
                .notes("Left at front door")
                .location("Customer Address")
                .build();

        DeliveryResponse response = deliveryService.updateDeliveryStatus(1L, request);

        assertEquals(DeliveryStatus.DELIVERED, response.getStatus());
        assertEquals("https://s3.logiflow.io/pod/123.jpg", response.getProofOfDeliveryUrl());
        assertEquals("Alice Smith", response.getRecipientName());
        assertNotNull(response.getDeliveredAt());
        assertTrue(sampleDriver.isAvailable()); // driver released

        verify(driverRepository, times(1)).save(sampleDriver);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.ROUTING_KEY_DELIVERY_STATUS_UPDATED),
                any(DeliveryStatusUpdatedEvent.class)
        );
    }

    @Test
    @DisplayName("Should throw InvalidDeliveryStateException when modifying already DELIVERED delivery")
    void testUpdateDeliveryStatus_AlreadyDelivered() {
        sampleDelivery.setStatus(DeliveryStatus.DELIVERED);
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(sampleDelivery));

        UpdateDeliveryStatusRequest request = UpdateDeliveryStatusRequest.builder()
                .status(DeliveryStatus.OUT_FOR_DELIVERY)
                .build();

        assertThrows(InvalidDeliveryStateException.class, () -> deliveryService.updateDeliveryStatus(1L, request));
    }
}
