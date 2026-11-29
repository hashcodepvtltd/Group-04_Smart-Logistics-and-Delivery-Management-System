package com.logiflow.tracking.repository;

import com.logiflow.tracking.entity.ShipmentTracking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipmentTrackingRepository extends JpaRepository<ShipmentTracking, Long> {

    Optional<ShipmentTracking> findByTrackingNumber(String trackingNumber);

    Optional<ShipmentTracking> findByOrderNumber(String orderNumber);

    Optional<ShipmentTracking> findByOrderId(Long orderId);
}
