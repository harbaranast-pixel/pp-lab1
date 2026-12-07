package org.example.service;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.repository.CarRepository;
import org.example.exception.DuplicateResourceException;
import org.example.exception.ResourceNotFoundException;
import org.example.testutil.EntityTestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CarServiceTest {
    private CarRepository carRepository;
    private ClientService clientService;
    private CarService carService;
    private Client owner;
    private Car car;

    @BeforeEach
    void setUp() {
        carRepository = mock(CarRepository.class);
        clientService = mock(ClientService.class);
        carService = new CarService(carRepository, clientService);
        owner = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(owner, "id", 1L);
        car = new Car("VIN123", "Toyota", "Camry", 2020, owner);
    }

    @Test
    void registerCar_shouldSaveCarForRegisteredOwner() {
        // Given
        when(carRepository.existsById("VIN123")).thenReturn(false);
        when(clientService.findById(1L)).thenReturn(Optional.of(owner));
        when(carRepository.save(car)).thenReturn(car);

        // When
        Car registeredCar = carService.registerCar(car);

        // Then
        assertSame(car, registeredCar);
        verify(carRepository).save(car);
    }

    @Test
    void registerCar_shouldRejectDuplicateVinWithoutSaving() {
        // Given
        when(carRepository.existsById("VIN123")).thenReturn(true);

        // When
        DuplicateResourceException exception = assertThrows(DuplicateResourceException.class,
                () -> carService.registerCar(car));

        // Then
        assertEquals("Car with this VIN is already registered in the service.", exception.getMessage());
        verify(clientService, never()).findById(1L);
        verify(carRepository, never()).save(car);
    }

    @Test
    void registerCar_shouldRejectOwnerWithoutIdBeforeLookingUpClient() {
        // Given
        EntityTestUtils.setField(owner, "id", null);
        when(carRepository.existsById("VIN123")).thenReturn(false);

        // When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> carService.registerCar(car));

        // Then
        assertEquals("Car owner is not registered in this service.", exception.getMessage());
        verify(clientService, never()).findById(org.mockito.ArgumentMatchers.any());
        verify(carRepository, never()).save(car);
    }

    @Test
    void registerCar_shouldRejectUnknownOwnerWithoutSaving() {
        // Given
        when(carRepository.existsById("VIN123")).thenReturn(false);
        when(clientService.findById(1L)).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> carService.registerCar(car));

        // Then
        assertEquals("Car owner is not registered in this service.", exception.getMessage());
        verify(carRepository, never()).save(car);
    }

    @Test
    void getByVin_shouldReturnFoundCar() {
        // Given
        when(carRepository.findById("VIN123")).thenReturn(Optional.of(car));

        // When
        Car foundCar = carService.getByVin("VIN123");

        // Then
        assertSame(car, foundCar);
    }

    @Test
    void getByVin_shouldThrowWhenCarIsNotFound() {
        // Given
        when(carRepository.findById("VIN999")).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> carService.getByVin("VIN999"));

        // Then
        assertEquals("Car is not registered in this service.", exception.getMessage());
    }
}
