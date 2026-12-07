package org.example.repository;

import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

@NullMarked
public interface RepairOrderRepository extends JpaRepository<RepairOrder, String> {
    boolean existsByMechanic_IdAndStatusAndIdNot(Long mechanicId, StatusOrder status, String orderId);

    @Override
    @EntityGraph(attributePaths = {"tasks", "car", "client", "mechanic"})
    Optional<RepairOrder> findById(String id);

    @Override
    @EntityGraph(attributePaths = {"tasks", "car", "client", "mechanic"})
    List<RepairOrder> findAll();

    @EntityGraph(attributePaths = {"tasks", "car", "client", "mechanic"})
    List<RepairOrder> findByStatus(StatusOrder status);
}