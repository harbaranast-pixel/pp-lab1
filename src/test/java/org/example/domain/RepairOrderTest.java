package org.example.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class RepairOrderTest {
    @Test
    void settersAndGetters_StoreOrderDetailsAndRelationships() {
        // Given
        RepairOrder order = new RepairOrder();
        Car car = new Car();
        Client client = new Client();
        Mechanic mechanic = new Mechanic();
        Task task = new Task();
        List<Task> tasks = new ArrayList<>(List.of(task));
        LocalDateTime completedAt = LocalDateTime.of(2026, 11, 22, 12, 0);

        // When
        order.setId("order-123");
        order.setCar(car);
        order.setClient(client);
        order.setMechanic(mechanic);
        order.setStatus(StatusOrder.COMPLETED);
        order.setCommercialPrice(new BigDecimal("125.50"));
        order.setCompletedAt(completedAt);
        order.setTasks(tasks);

        // Then
        assertEquals("order-123", order.getId());
        assertSame(car, order.getCar());
        assertSame(client, order.getClient());
        assertSame(mechanic, order.getMechanic());
        assertEquals(StatusOrder.COMPLETED, order.getStatus());
        assertEquals(0, new BigDecimal("125.50").compareTo(order.getCommercialPrice()));
        assertEquals(completedAt, order.getCompletedAt());
        assertSame(tasks, order.getTasks());
    }
}
