package org.example.web;

import jakarta.validation.Valid;
import org.example.domain.Car;
import org.example.service.AutoRepairService;
import org.example.web.dto.CarResponse;
import org.example.web.dto.RegisterCarRequest;
import org.example.web.mapper.ApiMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/cars")
public class CarController {
    private AutoRepairService autoRepairService;
    private final ApiMapper mapper;


    public CarController(AutoRepairService autoRepairService, ApiMapper mapper) {
        this.autoRepairService = autoRepairService;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<CarResponse> registerCar(@Valid @RequestBody RegisterCarRequest request) {
        Car created = autoRepairService.registerCar(
                request.vinCode(), request.brand(), request.model(), request.year(), request.ownerId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{vinCode}")
                .buildAndExpand(created.getVinCode())
                .toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(created));
    }

    @GetMapping("/{vinCode}")
    public CarResponse getCarByVin(@PathVariable String vinCode) {
        return mapper.toResponse(autoRepairService.getCarByVin(vinCode));    }
}