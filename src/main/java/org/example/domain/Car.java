package org.example.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.example.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "cars")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Car {
    @Id
    @Column(name = "vin_code", length = 50)
    private String vinCode;

    @Column(nullable = false, length = 100)
    private String brand;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(name = "manufacturing_year", nullable = false)
    private int year;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private Client owner;

    @OneToMany(mappedBy = "car")
    @Getter(AccessLevel.NONE)
    private List<RepairOrder> repairOrders = new ArrayList<>();

    public Car(String vinCode, String brand, String model, int year, Client owner) {
        if (vinCode == null || vinCode.isBlank()) {
            throw new IllegalArgumentException("VIN code cannot be empty.");
        }
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("Brand cannot be blank.");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Model cannot be blank.");
        }
        if (year < Constants.MIN_MANUFACTURING_YEAR) {
            throw new IllegalArgumentException("Year is invalid.");
        }
        if (owner == null) {
            throw new IllegalArgumentException("Car must have an owner.");
        }
        this.vinCode = vinCode;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.owner = owner;
        owner.addCar(this);
    }

    public List<RepairOrder> getRepairOrders() {
        return Collections.unmodifiableList(repairOrders);
    }

    void addRepairOrder(RepairOrder repairOrder) {
        if (repairOrder != null && !repairOrders.contains(repairOrder)) {
            repairOrders.add(repairOrder);
        }
    }

}
