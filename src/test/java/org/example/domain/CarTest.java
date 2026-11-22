package org.example.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class CarTest {
    @Test
    void settersAndGetters_StoreCarDetailsAndRelationships() {
        // Given
        Car car = new Car();
        Client owner = new Client();
        RepairOrder order = new RepairOrder();
        List<RepairOrder> orders = new ArrayList<>(List.of(order));

        // When
        car.setVinCode("VIN123");
        car.setBrand("Toyota");
        car.setModel("Camry");
        car.setYear(2020);
        car.setOwner(owner);
        car.setRepairOrders(orders);

        // Then
        assertEquals("VIN123", car.getVinCode());
        assertEquals("Toyota", car.getBrand());
        assertEquals("Camry", car.getModel());
        assertEquals(2020, car.getYear());
        assertSame(owner, car.getOwner());
        assertSame(orders, car.getRepairOrders());
    }
}
