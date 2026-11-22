package org.example.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskTest {
    @Test
    void settersAndGetters_StoreTaskDetailsAndRelationships() {
        // Given
        Task task = new Task();
        RepairOrder order = new RepairOrder();

        // When
        task.setId(9L);
        task.setRepairOrder(order);
        task.setDescription("Brake repair");
        task.setDetailPrice(new BigDecimal("45.00"));
        task.setWorkPrice(new BigDecimal("60.00"));
        task.setTime(30);
        task.setCompleted(true);

        // Then
        assertEquals(9L, task.getId());
        assertSame(order, task.getRepairOrder());
        assertEquals("Brake repair", task.getDescription());
        assertEquals(0, new BigDecimal("45.00").compareTo(task.getDetailPrice()));
        assertEquals(0, new BigDecimal("60.00").compareTo(task.getWorkPrice()));
        assertEquals(30, task.getTime());
        assertTrue(task.isCompleted());
    }
}
