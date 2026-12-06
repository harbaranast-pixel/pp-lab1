package org.example.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "tasks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repair_order_id", nullable = false)
    private RepairOrder repairOrder;

    @Column(nullable = false)
    private String description;

    @Column(name = "detail_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal detailPrice;

    @Column(name = "work_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal workPrice;

    @Column(name = "time_minutes", nullable = false)
    private int time;

    @Column(name = "is_completed", nullable = false)
    private boolean completed;

    public Task(String description, BigDecimal detailPrice, BigDecimal workPrice, int time) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description cannot be blank.");
        }
        if (detailPrice == null || detailPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Detail price cannot be null or negative.");
        }
        if (workPrice == null || workPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Work price cannot be null or negative.");
        }
        if (time < 0) {
            throw new IllegalArgumentException("Time cannot be negative.");
        }
        this.description = description;
        this.detailPrice = detailPrice;
        this.workPrice = workPrice;
        this.time = time;
        this.completed = false;
    }

    public void markCompleted() {
        this.completed = true;
    }

    public BigDecimal getTotalCost() {
        return detailPrice.add(workPrice);
    }

    void attachToOrder(RepairOrder repairOrder) {
        if (repairOrder == null) {
            throw new IllegalArgumentException("Repair order cannot be null.");
        }
        if (repairOrder != null && repairOrder == this.repairOrder) {
            throw new IllegalArgumentException("Only new tasks can be added to an order.");
        }
        if (id != null || this.repairOrder != null) {
            throw new IllegalArgumentException("Only new tasks can be added to an order.");
        }
        this.repairOrder = repairOrder;
    }
}
