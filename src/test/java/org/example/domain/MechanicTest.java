package org.example.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class MechanicTest {
    @Test
    void settersAndGetters_StoreMechanicDetailsAndRelationships() {
        // Given
        Mechanic mechanic = new Mechanic();
        RepairOrder order = new RepairOrder();
        List<RepairOrder> orders = new ArrayList<>(List.of(order));

        // When
        mechanic.setId(5L);
        mechanic.setName("Jordan");
        mechanic.setSpecialization("Engine");
        mechanic.setRepairOrders(orders);

        // Then
        assertEquals(5L, mechanic.getId());
        assertEquals("Jordan", mechanic.getName());
        assertEquals("Engine", mechanic.getSpecialization());
        assertSame(orders, mechanic.getRepairOrders());
    }
}
