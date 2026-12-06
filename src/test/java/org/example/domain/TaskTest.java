package org.example.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskTest {
    @Test
    void constructor_shouldStoreFieldsAndStartIncomplete() {
        // Given / When
        Task task = new Task("Oil change", new BigDecimal("25.00"), new BigDecimal("10.00"), 30);

        // Then
        assertEquals("Oil change", task.getDescription());
        assertEquals(new BigDecimal("25.00"), task.getDetailPrice());
        assertEquals(new BigDecimal("10.00"), task.getWorkPrice());
        assertEquals(30, task.getTime());
        assertFalse(task.isCompleted());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidDescription(String description) {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Task(description, BigDecimal.ZERO, BigDecimal.ZERO, 0));

        // Then
        assertEquals("Description cannot be blank.", exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1.00"})
    void constructor_shouldRejectNegativeDetailPrice(BigDecimal detailPrice) {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Task("Oil change", detailPrice, BigDecimal.ZERO, 0));

        // Then
        assertEquals("Detail price cannot be null or negative.", exception.getMessage());
    }

    @Test
    void constructor_shouldRejectNullDetailPrice() {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Task("Oil change", null, BigDecimal.ZERO, 0));

        // Then
        assertEquals("Detail price cannot be null or negative.", exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1.00"})
    void constructor_shouldRejectNegativeWorkPrice(BigDecimal workPrice) {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Task("Oil change", BigDecimal.ZERO, workPrice, 0));

        // Then
        assertEquals("Work price cannot be null or negative.", exception.getMessage());
    }

    @Test
    void constructor_shouldRejectNullWorkPrice() {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Task("Oil change", BigDecimal.ZERO, null, 0));

        // Then
        assertEquals("Work price cannot be null or negative.", exception.getMessage());
    }

    @Test
    void constructor_shouldAcceptZeroPrices() {
        // Given / When
        Task task = new Task("Inspection", BigDecimal.ZERO, BigDecimal.ZERO, 0);

        // Then
        assertEquals(BigDecimal.ZERO, task.getDetailPrice());
        assertEquals(BigDecimal.ZERO, task.getWorkPrice());
    }

    @Test
    void constructor_shouldRejectNegativeTime() {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Task("Oil change", BigDecimal.ZERO, BigDecimal.ZERO, -1));

        // Then
        assertEquals("Time cannot be negative.", exception.getMessage());
    }

    @Test
    void markCompleted_shouldMarkTaskComplete() {
        // Given
        Task task = new Task("Oil change", BigDecimal.ZERO, BigDecimal.ZERO, 0);

        // When
        task.markCompleted();

        // Then
        assertTrue(task.isCompleted());
    }

    @Test
    void getTotalCost_shouldAddDetailAndWorkPrices() {
        // Given
        Task task = new Task("Oil change", new BigDecimal("25.25"), new BigDecimal("10.50"), 30);

        // When
        BigDecimal totalCost = task.getTotalCost();

        // Then
        assertEquals(new BigDecimal("35.75"), totalCost);
    }

    @Test
    void attachToOrder_shouldAllowOnlyOneAttachment() {
        // Given
        Task task = new Task("Oil change", BigDecimal.ZERO, BigDecimal.ZERO, 0);
        RepairOrder order = new RepairOrder(
                new Car("VIN123", "Toyota", "Camry", 2020, new Client("Alex", "555-0100")),
                new Client("Sam", "555-0101"));

        // When
        task.attachToOrder(order);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> task.attachToOrder(order));

        // Then
        assertEquals(order, task.getRepairOrder());
        assertEquals("Only new tasks can be added to an order.", exception.getMessage());
    }
}
