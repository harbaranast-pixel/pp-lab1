package org.example.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MechanicTest {
    @Test
    void constructor_shouldStoreFields() {
        // Given / When
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");

        // Then
        assertEquals("Jordan Lee", mechanic.getName());
        assertEquals("Motor", mechanic.getSpecialization());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidName(String name) {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Mechanic(name, "Motor"));

        // Then
        assertEquals("Mechanic's name cannot be blank.", exception.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidSpecialization(String specialization) {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Mechanic("Jordan Lee", specialization));

        // Then
        assertEquals("Mechanic's specialization cannot be blank.", exception.getMessage());
    }

    @Test
    void getRepairOrders_shouldReturnUnmodifiableList() {
        // Given
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");

        // When / Then
        assertThrows(UnsupportedOperationException.class, () -> mechanic.getRepairOrders().clear());
    }
}
