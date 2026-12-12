package org.example.service;

import org.example.domain.Mechanic;
import org.example.repository.MechanicRepository;
import org.example.exception.ResourceNotFoundException;
import org.example.testutil.EntityTestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MechanicServiceTest {
    private MechanicRepository mechanicRepository;
    private MechanicService mechanicService;

    @BeforeEach
    void setUp() {
        mechanicRepository = mock(MechanicRepository.class);
        mechanicService = new MechanicService(mechanicRepository);
    }

    @Test
    void registerMechanic_shouldSaveMechanic() {
        // Given
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        when(mechanicRepository.save(mechanic)).thenReturn(mechanic);

        // When
        Mechanic registeredMechanic = mechanicService.registerMechanic(mechanic);

        // Then
        assertSame(mechanic, registeredMechanic);
        verify(mechanicRepository).save(mechanic);
    }

    @Test
    void getById_shouldReturnFoundMechanic() {
        // Given
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        ReflectionTestUtils.setField(mechanic, "id", 7L);
        when(mechanicRepository.findById(7L)).thenReturn(Optional.of(mechanic));

        // When
        Mechanic foundMechanic = mechanicService.getById(7L);

        // Then
        assertSame(mechanic, foundMechanic);
    }

    @Test
    void getById_shouldThrowWhenMechanicIsNotFound() {
        // Given
        when(mechanicRepository.findById(7L)).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> mechanicService.getById(7L));

        // Then
        assertEquals("Mechanic is not registered in this service.", exception.getMessage());
    }

    @Test
    void findByNameAndSpecialization_shouldDelegateToRepository() {
        // Given
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        when(mechanicRepository.findByNameAndSpecialization("Jordan Lee", "Motor"))
                .thenReturn(Optional.of(mechanic));

        // When
        Optional<Mechanic> foundMechanic =
                mechanicService.findByNameAndSpecialization("Jordan Lee", "Motor");

        // Then
        assertEquals(Optional.of(mechanic), foundMechanic);
        verify(mechanicRepository).findByNameAndSpecialization("Jordan Lee", "Motor");
    }
}
