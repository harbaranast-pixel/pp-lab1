package org.example.service;

import org.example.exception.DuplicateResourceException;
import org.example.exception.ResourceNotFoundException;
import org.example.domain.Client;
import org.example.repository.ClientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ClientService {
    private ClientRepository clientRepository;

    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    @Transactional
    public Client registerClient(Client client) {
        if (clientRepository.findByPhone(client.getPhone()).isPresent()) {
            throw new DuplicateResourceException("Client with this phone is already registered in the service.");
        }
        return clientRepository.save(client);
    }

    @Transactional(readOnly = true)
    public Optional<Client> findById(Long id) {
        return clientRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Client getById(Long id) {
        return findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client is not registered in this service."));
    }

    @Transactional(readOnly = true)
    public Optional<Client> findByPhone(String phone) {
        return clientRepository.findByPhone(phone);
    }
}
