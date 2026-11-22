package org.example.repository;

import org.example.domain.Mechanic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MechanicRepository extends JpaRepository<Mechanic, Long> {
    Optional<Mechanic> findByNameAndSpecialization(String name, String specialization);
}
