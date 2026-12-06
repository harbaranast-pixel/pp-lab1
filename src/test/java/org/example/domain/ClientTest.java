package org.example.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientTest {
    @Test
    void constructor_shouldStoreFields() {
        // Given / When
        Client client = new Client("Alex Morgan", "555-0100");

        // Then
        assertEquals("Alex Morgan", client.getName());
        assertEquals("555-0100", client.getPhone());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidName(String name) {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Client(name, "555-0100"));

        // Then
        assertEquals("Client name and phone cannot be blank.", exception.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidPhone(String phone) {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Client("Alex Morgan", phone));

        // Then
        assertEquals("Client name and phone cannot be blank.", exception.getMessage());
    }

    @Test
    void getCars_shouldReturnUnmodifiableList() {
        // Given
        Client client = new Client("Alex", "555-0100");

        // When / Then
        assertThrows(UnsupportedOperationException.class, () -> client.getCars().clear());
    }

    @Test
    void getRepairOrders_shouldReturnUnmodifiableList() {
        // Given
        Client client = new Client("Alex", "555-0100");

        // When / Then
        assertThrows(UnsupportedOperationException.class, () -> client.getRepairOrders().clear());
    }
}
