package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.exception.DuplicateResourceException;
import org.example.exception.ResourceNotFoundException;
import org.example.domain.Car;
import org.example.domain.Client;
import org.example.repository.CarRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@RequiredArgsConstructor
@Service
public class CarService {
    private final CarRepository carRepository;
    private final ClientService clientService;

    @Transactional
    public Car registerCar(Car car) {
        if (carRepository.existsById(car.getVinCode())) {
            throw new DuplicateResourceException("Car with this VIN is already registered in the service.");
        }
        Long ownerId = car.getOwner().getId();
        if (ownerId == null) {
            throw new IllegalArgumentException("Car owner is not registered in this service.");
        }
        clientService.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Car owner is not registered in this service."));
        return carRepository.save(car);
    }

    @Transactional(readOnly = true)
    public Optional<Car> findByVin(String vinCode) {
        return carRepository.findById(vinCode);
    }

    @Transactional(readOnly = true)
    public Car getByVin(String vinCode) {
        return findByVin(vinCode)
                .orElseThrow(() -> new ResourceNotFoundException("Car is not registered in this service."));
    }

    @Transactional
    public Car registerCar(String vinCode, String brand, String model, int year, Long ownerId) {
        Client owner = clientService.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Car owner is not registered in this service."));
        Car car = new Car(vinCode, brand, model, year, owner);
        return registerCar(car);
    }
}
