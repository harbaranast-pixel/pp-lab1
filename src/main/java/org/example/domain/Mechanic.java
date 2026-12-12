package org.example.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "mechanics")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Mechanic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 100)
    private String specialization;

    @OneToMany(mappedBy = "mechanic")
    @Getter(AccessLevel.NONE)
    private List<RepairOrder> repairOrders = new ArrayList<>();

    public Mechanic(String name, String specialization) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Mechanic's name cannot be blank.");
        }
        if (specialization == null || specialization.isBlank()) {
            throw new IllegalArgumentException("Mechanic's specialization cannot be blank.");
        }
        this.name = name;
        this.specialization = specialization;
    }

    public List<RepairOrder> getRepairOrders() {
        return Collections.unmodifiableList(repairOrders);
    }

    void addRepairOrder(RepairOrder repairOrder) {
        if (repairOrder != null && !repairOrders.contains(repairOrder)) {
            repairOrders.add(repairOrder);
        }
    }

    void removeRepairOrder(RepairOrder repairOrder) {
        repairOrders.remove(repairOrder);
    }
}
