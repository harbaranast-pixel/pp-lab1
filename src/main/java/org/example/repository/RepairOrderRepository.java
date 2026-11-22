package org.example.repository;

import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, String> {
    boolean existsByMechanic_IdAndStatusAndIdNot(Long mechanicId, StatusOrder status, String orderId);
}
