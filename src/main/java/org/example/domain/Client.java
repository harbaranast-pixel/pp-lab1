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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "clients")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Client {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 50, unique = true)
    private String phone;

    @OneToMany(mappedBy = "owner")
    @Getter(AccessLevel.NONE)
    private List<Car> cars = new ArrayList<>();

    @OneToMany(mappedBy = "client")
    @Getter(AccessLevel.NONE)
    private List<RepairOrder> repairOrders = new ArrayList<>();

    public Client(String name, String phone) {
        if (name == null || name.isBlank() || phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Client name and phone cannot be blank.");
        }
        this.name = name;
        this.phone = phone;
    }

    public List<Car> getCars() {
        return Collections.unmodifiableList(cars);
    }

    public List<RepairOrder> getRepairOrders() {
        return Collections.unmodifiableList(repairOrders);
    }

    void addCar(Car car) {
        if (car != null && !cars.contains(car)) {
            cars.add(car);
        }
    }

    void addRepairOrder(RepairOrder repairOrder) {
        if (repairOrder != null && !repairOrders.contains(repairOrder)) {
            repairOrders.add(repairOrder);
        }
    }
}
