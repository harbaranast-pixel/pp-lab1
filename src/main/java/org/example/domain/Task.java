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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "tasks")
@Getter
@Setter
@NoArgsConstructor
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
}
