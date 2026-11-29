package com.logiflow.delivery.repository;

import com.logiflow.delivery.entity.Delivery;
import com.logiflow.delivery.entity.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    Optional<Delivery> findByTrackingNumber(String trackingNumber);

    List<Delivery> findByOrderId(Long orderId);

    List<Delivery> findByDriverId(Long driverId);

    List<Delivery> findByStatus(DeliveryStatus status);

    List<Delivery> findByStatusAndDriverId(DeliveryStatus status, Long driverId);
}
