package com.logiflow.tracking.service;

import com.logiflow.tracking.dto.AddCheckpointRequest;
import com.logiflow.tracking.dto.ShipmentTrackingResponse;
import com.logiflow.tracking.entity.ShipmentTracking;
import com.logiflow.tracking.entity.TrackingCheckpoint;
import com.logiflow.tracking.event.DeliveryStatusUpdatedEvent;
import com.logiflow.tracking.exception.TrackingNotFoundException;
import com.logiflow.tracking.repository.ShipmentTrackingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrackingServiceTest {

    @Mock
    private ShipmentTrackingRepository shipmentTrackingRepository;

    @InjectMocks
    private TrackingService trackingService;

    private ShipmentTracking sampleTracking;
    private TrackingCheckpoint sampleCheckpoint;

    @BeforeEach
    void setUp() {
        sampleCheckpoint = TrackingCheckpoint.builder()
                .id(1L)
                .status("OUT_FOR_DELIVERY")
                .location("Central Sorting Hub, Colombo")
                .latitude(6.9271)
                .longitude(79.8612)
                .description("Dispatched from sorting facility")
                .timestamp(LocalDateTime.now())
                .build();

        sampleTracking = ShipmentTracking.builder()
                .id(1L)
                .trackingNumber("TRK-2026-ABCD1234")
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .currentStatus("OUT_FOR_DELIVERY")
                .currentLocation("Central Sorting Hub, Colombo")
                .estimatedDeliveryTime(LocalDateTime.now().plusHours(4))
                .checkpoints(new ArrayList<>(List.of(sampleCheckpoint)))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sampleCheckpoint.setShipmentTracking(sampleTracking);
    }

    @Test
    @DisplayName("Should return tracking details by tracking number")
    void testGetTrackingByTrackingNumber_Success() {
        when(shipmentTrackingRepository.findByTrackingNumber("TRK-2026-ABCD1234"))
                .thenReturn(Optional.of(sampleTracking));

        ShipmentTrackingResponse response = trackingService.getTrackingByTrackingNumber("TRK-2026-ABCD1234");

        assertNotNull(response);
        assertEquals("TRK-2026-ABCD1234", response.getTrackingNumber());
        assertEquals(100L, response.getOrderId());
        assertEquals("OUT_FOR_DELIVERY", response.getCurrentStatus());
        assertEquals(1, response.getCheckpoints().size());
    }

    @Test
    @DisplayName("Should throw TrackingNotFoundException when tracking number does not exist")
    void testGetTrackingByTrackingNumber_NotFound() {
        when(shipmentTrackingRepository.findByTrackingNumber("TRK-UNKNOWN"))
                .thenReturn(Optional.empty());

        assertThrows(TrackingNotFoundException.class, () ->
                trackingService.getTrackingByTrackingNumber("TRK-UNKNOWN"));
    }

    @Test
    @DisplayName("Should return tracking details by order number")
    void testGetTrackingByOrderNumber_Success() {
        when(shipmentTrackingRepository.findByOrderNumber("ORD-20261119-001"))
                .thenReturn(Optional.of(sampleTracking));

        ShipmentTrackingResponse response = trackingService.getTrackingByOrderNumber("ORD-20261119-001");

        assertNotNull(response);
        assertEquals("ORD-20261119-001", response.getOrderNumber());
        assertEquals("TRK-2026-ABCD1234", response.getTrackingNumber());
    }

    @Test
    @DisplayName("Should add checkpoint and update currentStatus/currentLocation")
    void testAddCheckpoint_Success() {
        when(shipmentTrackingRepository.findByTrackingNumber("TRK-2026-ABCD1234"))
                .thenReturn(Optional.of(sampleTracking));
        when(shipmentTrackingRepository.save(any(ShipmentTracking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AddCheckpointRequest request = AddCheckpointRequest.builder()
                .status("IN_TRANSIT")
                .location("Galle Road Junction")
                .latitude(6.8500)
                .longitude(79.8650)
                .description("Vehicle passed Galle Road")
                .timestamp(LocalDateTime.now())
                .build();

        ShipmentTrackingResponse response = trackingService.addCheckpoint("TRK-2026-ABCD1234", request);

        assertEquals("IN_TRANSIT", response.getCurrentStatus());
        assertEquals("Galle Road Junction", response.getCurrentLocation());
        assertEquals(2, response.getCheckpoints().size());
        verify(shipmentTrackingRepository, times(1)).save(sampleTracking);
    }

    @Test
    @DisplayName("Should update estimatedDeliveryTime (ETA)")
    void testUpdateEta_Success() {
        LocalDateTime newEta = LocalDateTime.now().plusDays(1);
        when(shipmentTrackingRepository.findByTrackingNumber("TRK-2026-ABCD1234"))
                .thenReturn(Optional.of(sampleTracking));
        when(shipmentTrackingRepository.save(any(ShipmentTracking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShipmentTrackingResponse response = trackingService.updateEta("TRK-2026-ABCD1234", newEta);

        assertEquals(newEta, response.getEstimatedDeliveryTime());
        verify(shipmentTrackingRepository, times(1)).save(sampleTracking);
    }

    @Test
    @DisplayName("Should auto-create tracking and checkpoint from DeliveryStatusUpdatedEvent when not yet present")
    void testProcessDeliveryStatusUpdated_NewTracking() {
        DeliveryStatusUpdatedEvent event = DeliveryStatusUpdatedEvent.builder()
                .deliveryId(5L)
                .orderId(200L)
                .orderNumber("ORD-200")
                .trackingNumber("TRK-NEW-2026")
                .status("ASSIGNED")
                .location("Hub Colombo")
                .updatedAt(LocalDateTime.now())
                .build();

        when(shipmentTrackingRepository.findByTrackingNumber("TRK-NEW-2026"))
                .thenReturn(Optional.empty());
        when(shipmentTrackingRepository.save(any(ShipmentTracking.class)))
                .thenAnswer(invocation -> {
                    ShipmentTracking st = invocation.getArgument(0);
                    st.setId(10L);
                    st.setCreatedAt(LocalDateTime.now());
                    st.setUpdatedAt(LocalDateTime.now());
                    return st;
                });

        ShipmentTrackingResponse response = trackingService.processDeliveryStatusUpdated(event);

        assertNotNull(response);
        assertEquals("TRK-NEW-2026", response.getTrackingNumber());
        assertEquals("ASSIGNED", response.getCurrentStatus());
        assertEquals("Hub Colombo", response.getCurrentLocation());
        assertEquals(1, response.getCheckpoints().size());
        verify(shipmentTrackingRepository, times(1)).save(any(ShipmentTracking.class));
    }

    @Test
    @DisplayName("Should append checkpoint to existing tracking from DeliveryStatusUpdatedEvent")
    void testProcessDeliveryStatusUpdated_ExistingTracking() {
        DeliveryStatusUpdatedEvent event = DeliveryStatusUpdatedEvent.builder()
                .deliveryId(1L)
                .orderId(100L)
                .orderNumber("ORD-20261119-001")
                .trackingNumber("TRK-2026-ABCD1234")
                .status("DELIVERED")
                .location("Customer Address")
                .updatedAt(LocalDateTime.now())
                .build();

        when(shipmentTrackingRepository.findByTrackingNumber("TRK-2026-ABCD1234"))
                .thenReturn(Optional.of(sampleTracking));
        when(shipmentTrackingRepository.save(any(ShipmentTracking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShipmentTrackingResponse response = trackingService.processDeliveryStatusUpdated(event);

        assertEquals("DELIVERED", response.getCurrentStatus());
        assertEquals("Customer Address", response.getCurrentLocation());
        assertEquals(2, response.getCheckpoints().size());
        verify(shipmentTrackingRepository, times(1)).save(sampleTracking);
    }
}
