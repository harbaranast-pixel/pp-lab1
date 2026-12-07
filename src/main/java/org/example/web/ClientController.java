package org.example.web;

import jakarta.validation.Valid;
import org.example.domain.Client;
import org.example.exception.ResourceNotFoundException;
import org.example.service.AutoRepairService;
import org.example.web.dto.ClientResponse;
import org.example.web.dto.RegisterClientRequest;
import org.example.web.mapper.ApiMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/clients")
public class ClientController {
    private final AutoRepairService autoRepairService;
    private final ApiMapper mapper;

    public ClientController(AutoRepairService autoRepairService, ApiMapper mapper) {
        this.autoRepairService = autoRepairService;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<ClientResponse> registerClient(@Valid @RequestBody RegisterClientRequest request) {
        Client created = autoRepairService.registerClient(mapper.toClient(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(created));
    }

    @GetMapping("/{id}")
    public ClientResponse getClientById(@PathVariable Long id) {
        return mapper.toResponse(autoRepairService.getClientById(id));
    }

    @GetMapping("/search")
    public ClientResponse findClientByPhone(@RequestParam String phone) {
        Client client = autoRepairService.findClientByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("Client is not registered in this service."));
        return mapper.toResponse(client);
    }
}