package org.example.service;

import org.example.exception.ResourceNotFoundException;
import org.example.domain.Mechanic;
import org.example.repository.MechanicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class MechanicService {
    private MechanicRepository mechanicRepository;

    public MechanicService(MechanicRepository mechanicRepository) {
        this.mechanicRepository = mechanicRepository;
    }

    @Transactional
    public Mechanic registerMechanic(Mechanic mechanic) {
        return mechanicRepository.save(mechanic);
    }

    @Transactional(readOnly = true)
    public Optional<Mechanic> findById(Long id) {
        return mechanicRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Mechanic getById(Long id) {
        return findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic is not registered in this service."));
    }

    @Transactional(readOnly = true)
    public Optional<Mechanic> findByNameAndSpecialization(String name, String specialization) {
        return mechanicRepository.findByNameAndSpecialization(name, specialization);
    }
}
