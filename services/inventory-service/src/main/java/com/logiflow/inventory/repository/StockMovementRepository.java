package com.logiflow.inventory.repository;

import com.logiflow.inventory.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByProductId(String productId);

    List<StockMovement> findByReferenceOrderId(String referenceOrderId);
}

