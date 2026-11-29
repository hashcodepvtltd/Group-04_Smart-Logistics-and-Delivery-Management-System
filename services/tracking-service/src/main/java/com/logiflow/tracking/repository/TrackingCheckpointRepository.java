package com.logiflow.tracking.repository;

import com.logiflow.tracking.entity.TrackingCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrackingCheckpointRepository extends JpaRepository<TrackingCheckpoint, Long> {

    List<TrackingCheckpoint> findByShipmentTrackingIdOrderByTimestampDesc(Long shipmentTrackingId);
}
