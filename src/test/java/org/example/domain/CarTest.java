package org.example.domain;

import org.example.Constants;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarTest {
    @Test
    void constructor_shouldStoreFieldsAndRegisterWithOwner() {
        // Given
        Client owner = new Client("Alex", "555-0100");

        // When
        Car car = new Car("VIN123", "Toyota", "Camry", Constants.MIN_MANUFACTURING_YEAR, owner);

        // Then
        assertEquals("VIN123", car.getVinCode());
        assertEquals("Toyota", car.getBrand());
        assertEquals("Camry", car.getModel());
        assertEquals(Constants.MIN_MANUFACTURING_YEAR, car.getYear());
        assertEquals(owner, car.getOwner());
        assertTrue(owner.getCars().contains(car));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidVin(String vinCode) {
        // Given
        Client owner = new Client("Alex", "555-0100");

        // When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Car(vinCode, "Toyota", "Camry", 2020, owner));

        // Then
        assertEquals("VIN code cannot be empty.", exception.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidBrand(String brand) {
        // Given
        Client owner = new Client("Alex", "555-0100");

        // When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Car("VIN123", brand, "Camry", 2020, owner));

        // Then
        assertEquals("Brand cannot be blank.", exception.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void constructor_shouldRejectInvalidModel(String model) {
        // Given
        Client owner = new Client("Alex", "555-0100");

        // When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Car("VIN123", "Toyota", model, 2020, owner));

        // Then
        assertEquals("Model cannot be blank.", exception.getMessage());
    }

    @Test
    void constructor_shouldRejectYearBelowMinimum() {
        // Given
        Client owner = new Client("Alex", "555-0100");

        // When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Car("VIN123", "Toyota", "Camry", Constants.MIN_MANUFACTURING_YEAR - 1, owner));

        // Then
        assertEquals("Year is invalid.", exception.getMessage());
    }

    @Test
    void constructor_shouldRejectNullOwner() {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Car("VIN123", "Toyota", "Camry", 2020, null));

        // Then
        assertEquals("Car must have an owner.", exception.getMessage());
    }

    @Test
    void getRepairOrders_shouldReturnUnmodifiableList() {
        // Given
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, new Client("Alex", "555-0100"));

        // When / Then
        assertThrows(UnsupportedOperationException.class, () -> car.getRepairOrders().clear());
    }
}
