package com.logiflow.warehouse.repository;

import com.logiflow.warehouse.entity.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    Optional<Warehouse> findByCode(String code);

    Optional<Warehouse> findFirstByActiveTrue();

    List<Warehouse> findByActive(boolean active);

    boolean existsByCode(String code);
}
