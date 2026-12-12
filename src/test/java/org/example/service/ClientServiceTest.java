package org.example.service;

import org.example.domain.Client;
import org.example.repository.ClientRepository;
import org.example.exception.DuplicateResourceException;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientServiceTest {
    private ClientRepository clientRepository;
    private ClientService clientService;

    @BeforeEach
    void setUp() {
        clientRepository = mock(ClientRepository.class);
        clientService = new ClientService(clientRepository);
    }

    @Test
    void registerClient_shouldSaveNewClient() {
        // Given
        Client client = new Client("Alex Morgan", "555-0100");
        when(clientRepository.findByPhone("555-0100")).thenReturn(Optional.empty());
        when(clientRepository.save(client)).thenReturn(client);

        // When
        Client registeredClient = clientService.registerClient(client);

        // Then
        assertSame(client, registeredClient);
        verify(clientRepository).save(client);
    }

    @Test
    void registerClient_shouldRejectDuplicatePhoneWithoutSaving() {
        // Given
        Client client = new Client("Alex Morgan", "555-0100");
        when(clientRepository.findByPhone("555-0100")).thenReturn(Optional.of(client));

        // When
        DuplicateResourceException exception = assertThrows(DuplicateResourceException.class,
                () -> clientService.registerClient(client));

        // Then
        assertEquals("Client with this phone is already registered in the service.", exception.getMessage());
        verify(clientRepository, never()).save(client);
    }

    @Test
    void getById_shouldReturnFoundClient() {
        // Given
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", 1L);
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));

        // When
        Client foundClient = clientService.getById(1L);

        // Then
        assertSame(client, foundClient);
    }

    @Test
    void getById_shouldThrowWhenClientIsNotFound() {
        // Given
        when(clientRepository.findById(1L)).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> clientService.getById(1L));

        // Then
        assertEquals("Client is not registered in this service.", exception.getMessage());
    }

    @Test
    void findByPhone_shouldDelegateToRepository() {
        // Given
        Client client = new Client("Alex Morgan", "555-0100");
        when(clientRepository.findByPhone("555-0100")).thenReturn(Optional.of(client));

        // When
        Optional<Client> foundClient = clientService.findByPhone("555-0100");

        // Then
        assertEquals(Optional.of(client), foundClient);
        verify(clientRepository).findByPhone("555-0100");
    }
}
