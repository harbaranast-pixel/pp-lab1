package org.example.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ClientTest {
    @Test
    void settersAndGetters_StoreClientDetailsAndRelationships() {
        // Given
        Client client = new Client();
        Car car = new Car();
        RepairOrder order = new RepairOrder();
        List<Car> cars = new ArrayList<>(List.of(car));
        List<RepairOrder> orders = new ArrayList<>(List.of(order));

        // When
        client.setId(12L);
        client.setName("Alex");
        client.setPhone("555-0100");
        client.setCars(cars);
        client.setRepairOrders(orders);

        // Then
        assertEquals(12L, client.getId());
        assertEquals("Alex", client.getName());
        assertEquals("555-0100", client.getPhone());
        assertSame(cars, client.getCars());
        assertSame(orders, client.getRepairOrders());
    }
}
