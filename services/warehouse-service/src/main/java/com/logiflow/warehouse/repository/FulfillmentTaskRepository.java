package com.logiflow.warehouse.repository;

import com.logiflow.warehouse.entity.FulfillmentTask;
import com.logiflow.warehouse.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FulfillmentTaskRepository extends JpaRepository<FulfillmentTask, Long> {

    List<FulfillmentTask> findByOrderId(Long orderId);

    List<FulfillmentTask> findByWarehouseId(Long warehouseId);

    List<FulfillmentTask> findByStatus(TaskStatus status);

    List<FulfillmentTask> findByWarehouseIdAndStatus(Long warehouseId, TaskStatus status);
}
