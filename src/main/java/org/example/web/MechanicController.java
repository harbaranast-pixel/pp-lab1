package org.example.web;

import jakarta.validation.Valid;
import org.example.domain.Mechanic;
import org.example.service.AutoRepairService;
import org.example.web.dto.MechanicResponse;
import org.example.web.dto.RegisterMechanicRequest;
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
@RequestMapping("/api/mechanics")
public class MechanicController {
    private final AutoRepairService autoRepairService;
    private final ApiMapper mapper;

    public MechanicController(AutoRepairService autoRepairService, ApiMapper mapper) {
        this.autoRepairService = autoRepairService;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<MechanicResponse> registerMechanic(@Valid @RequestBody RegisterMechanicRequest request) {
        Mechanic created = autoRepairService.registerMechanic(mapper.toMechanic(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(created));
    }

    @GetMapping("/{id}")
    public MechanicResponse getMechanicById(@PathVariable Long id) {
        return mapper.toResponse(autoRepairService.getMechanicById(id));    }
}