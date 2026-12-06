package org.example.service;

import org.example.domain.Car;
import org.example.repository.CarRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CarService {
    private CarRepository carRepository;
    private ClientService clientService;

    public CarService(CarRepository carRepository, ClientService clientService) {
        this.carRepository = carRepository;
        this.clientService = clientService;
    }

    @Transactional
    public Car registerCar(Car car) {
        if (carRepository.existsById(car.getVinCode())) {
            throw new IllegalArgumentException("Car with this VIN is already registered in the service.");
        }
        Long ownerId = car.getOwner().getId();
        if (ownerId == null) {
            throw new IllegalArgumentException("Car owner is not registered in this service.");
        }
        clientService.findById(ownerId)
                .orElseThrow(() -> new IllegalArgumentException("Car owner is not registered in this service."));
        return carRepository.save(car);
    }

    @Transactional(readOnly = true)
    public Optional<Car> findByVin(String vinCode) {
        return carRepository.findById(vinCode);
    }

    @Transactional(readOnly = true)
    public Car getByVin(String vinCode) {
        return findByVin(vinCode)
                .orElseThrow(() -> new IllegalArgumentException("Car is not registered in this service."));
    }
}
