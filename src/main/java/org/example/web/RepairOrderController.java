package org.example.web;


import org.example.web.dto.CreateTaskRequest;
import jakarta.validation.Valid;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.service.AutoRepairService;
import org.example.web.dto.AddTasksRequest;
import org.example.web.dto.AssignMechanicRequest;
import org.example.web.dto.CommercialCostResponse;
import org.example.web.dto.CreateOrderRequest;
import org.example.web.dto.RepairOrderResponse;
import org.example.web.dto.TaskResponse;
import org.example.web.mapper.ApiMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class RepairOrderController {
    private final AutoRepairService autoRepairService;
    private final ApiMapper mapper;

    public RepairOrderController(AutoRepairService autoRepairService, ApiMapper mapper) {
        this.autoRepairService = autoRepairService;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<RepairOrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        RepairOrder created = autoRepairService.createOrder(request.carVin(), request.clientId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(created));
    }

    @GetMapping
    public List<RepairOrderResponse> getOrders(@RequestParam(required = false) StatusOrder status) {
        return autoRepairService.getOrders(status).stream().map(mapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public RepairOrderResponse getOrder(@PathVariable String id) {
        return mapper.toResponse(autoRepairService.getOrder(id));
    }

    @GetMapping("/{id}/commercial-cost")
    public CommercialCostResponse getCommercialCost(@PathVariable String id) {
        BigDecimal cost = autoRepairService.calculateCommercialOrderCost(id);
        return new CommercialCostResponse(id, cost);
    }

    @PostMapping("/{id}/tasks")
    public ResponseEntity<RepairOrderResponse> addTask(
            @PathVariable String id,
            @Valid @RequestBody CreateTaskRequest request
    ) {
        RepairOrder order = autoRepairService.addTasksToOrder(id, List.of(mapper.toTask(request)));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(order));
    }

    @PostMapping("/{id}/tasks/batch")
    public ResponseEntity<RepairOrderResponse> addTasksBatch(
            @PathVariable String id,
            @Valid @RequestBody AddTasksRequest request
    ) {
        RepairOrder order = autoRepairService.addTasksToOrder(id, mapper.toTasks(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(order));
    }

    @PostMapping("/{id}/diagnose")
    public RepairOrderResponse diagnoseOrder(@PathVariable String id) {
        return mapper.toResponse(autoRepairService.diagnoseOrder(id));
    }

    @PostMapping("/{id}/approve")
    public RepairOrderResponse approveOrder(@PathVariable String id) {
        return mapper.toResponse(autoRepairService.approveOrder(id));
    }

    @PostMapping("/{id}/mechanic")
    public RepairOrderResponse assignMechanic(
            @PathVariable String id,
            @RequestBody(required = false) AssignMechanicRequest request
    ) {
        Long mechanicId = request == null ? null : request.mechanicId();
        return mapper.toResponse(autoRepairService.assignMechanic(id, mechanicId));
    }

    @PostMapping("/{id}/start")
    public RepairOrderResponse startOrder(@PathVariable String id) {
        return mapper.toResponse(autoRepairService.startOrder(id));
    }

    @PostMapping("/{id}/tasks/{taskId}/complete")
    public TaskResponse completeTask(@PathVariable String id, @PathVariable Long taskId) {
        return mapper.toResponse(autoRepairService.completeTask(id, taskId));
    }

    @PostMapping("/{id}/complete")
    public RepairOrderResponse completeOrder(@PathVariable String id) {
        return mapper.toResponse(autoRepairService.completeOrder(id));
    }

    @PostMapping("/{id}/cancel")
    public RepairOrderResponse cancelOrder(@PathVariable String id) {
        return mapper.toResponse(autoRepairService.cancelOrder(id));
    }
}