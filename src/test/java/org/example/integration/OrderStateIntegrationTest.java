package org.example.integration;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.exception.BusinessRuleViolationException;
import org.example.exception.DuplicateResourceException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.CarRepository;
import org.example.repository.ClientRepository;
import org.example.repository.MechanicRepository;
import org.example.repository.RepairOrderRepository;
import org.example.service.AutoRepairService;
import org.example.support.AbstractPostgresTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
@SpringBootTest
class OrderStateIntegrationTest extends AbstractPostgresTest {
    @Autowired private AutoRepairService service;
    @Autowired private RepairOrderRepository orderRepository;
    @Autowired private ClientRepository clientRepository;
    @Autowired private CarRepository carRepository;
    @Autowired private MechanicRepository mechanicRepository;

    @BeforeEach
    void cleanDatabase() {
        orderRepository.deleteAll();
        carRepository.deleteAll();
        mechanicRepository.deleteAll();
        clientRepository.deleteAll();
    }

    @Test
    void cancelOrder_shouldPersistCancelledStatus() {
        RepairOrder order = createdOrder();

        service.cancelOrder(order.getId());

        assertEquals(StatusOrder.CANCELLED, reload(order.getId()).getStatus());
    }

    @Test
    void completeOrder_shouldChangeNothingWhenTasksAreNotCompleted() {
        RepairOrder started = startedOrder();

        assertThrows(BusinessRuleViolationException.class,
                () -> service.completeOrder(started.getId()));

        RepairOrder persisted = reload(started.getId());
        assertEquals(StatusOrder.IN_PROGRESS, persisted.getStatus());
        assertNull(persisted.getCommercialPrice());
        assertNull(persisted.getCompletedAt());
    }

    @Test
    void completeTask_shouldPersistCompletedFlag() {
        RepairOrder started = startedOrder();
        Long taskId = reload(started.getId()).getTasks().get(0).getId();

        service.completeTask(started.getId(), taskId);

        assertTrue(reload(started.getId()).getTasks().get(0).isCompleted());
    }

    @Test
    void addTasksToOrder_shouldKeepTasksUnchangedWhenOrderIsCompleted() {
        RepairOrder started = startedOrder();
        Long taskId = reload(started.getId()).getTasks().get(0).getId();
        service.completeTask(started.getId(), taskId);
        service.completeOrder(started.getId());

        assertThrows(BusinessRuleViolationException.class,
                () -> service.addTasksToOrder(started.getId(), List.of(newTask("Late"))));

        assertEquals(1, reload(started.getId()).getTasks().size());
    }

    @Test
    void assignMechanic_shouldRejectUnknownMechanicAndKeepOrderWithoutMechanic() {
        RepairOrder order = createdOrder();

        assertThrows(ResourceNotFoundException.class,
                () -> service.assignMechanic(order.getId(), 999_999_999L));

        assertNull(reload(order.getId()).getMechanic());
    }

    @Test
    void getOrders_shouldReturnOnlyOrdersWithRequestedStatus() {
        RepairOrder created = createdOrder();
        RepairOrder cancelled = createdOrder();
        service.cancelOrder(cancelled.getId());

        List<RepairOrder> result = service.getOrders(StatusOrder.CANCELLED);

        assertEquals(1, result.size());
        assertEquals(cancelled.getId(), result.get(0).getId());
        assertTrue(result.stream().noneMatch(o -> o.getId().equals(created.getId())));
    }

    @Test
    void registerClient_shouldRejectDuplicatePhoneAndKeepOriginal() {
        String phone = "phone-" + UUID.randomUUID();
        service.registerClient(new Client("Original", phone));

        assertThrows(DuplicateResourceException.class,
                () -> service.registerClient(new Client("Duplicate", phone)));

        assertEquals("Original", clientRepository.findByPhone(phone).orElseThrow().getName());
    }

    @Test
    void registerCar_shouldRejectDuplicateVinAndKeepOriginal() {
        Client owner = service.registerClient(
                new Client("Owner", "phone-" + UUID.randomUUID()));
        String vin = "VIN-" + UUID.randomUUID();
        service.registerCar(vin, "Toyota", "Corolla", 2020, owner.getId());

        assertThrows(DuplicateResourceException.class,
                () -> service.registerCar(vin, "Honda", "Civic", 2021, owner.getId()));

        assertEquals("Toyota", carRepository.findById(vin).orElseThrow().getBrand());
    }

    @Test
    void database_shouldRejectTwoInProgressOrdersOfSameMechanic() {
        Mechanic mechanic = service.registerMechanic(
                new Mechanic("Mechanic " + UUID.randomUUID(), "Engine"));
        RepairOrder first = approvedOrder(mechanic);
        RepairOrder second = approvedOrder(mechanic);
        service.startOrder(first.getId());

        RepairOrder secondDetached = reload(second.getId());
        secondDetached.start();

        assertThrows(DataIntegrityViolationException.class,
                () -> orderRepository.saveAndFlush(secondDetached));
        assertEquals(StatusOrder.APPROVED, reload(second.getId()).getStatus());
    }

    private RepairOrder reload(String orderId) {
        return orderRepository.findById(orderId).orElseThrow();
    }

    private Task newTask(String description) {
        return new Task(description, new BigDecimal("100.00"), new BigDecimal("100.00"), 30);
    }

    private RepairOrder createdOrder() {
        String suffix = UUID.randomUUID().toString();
        Client client = service.registerClient(new Client("Client " + suffix, "phone-" + suffix));
        Car car = service.registerCar(new Car("VIN-" + suffix, "Brand", "Model", 2020, client));
        return service.createOrder(car.getVinCode(), client.getId());
    }

    private RepairOrder approvedOrder(Mechanic mechanic) {
        RepairOrder order = createdOrder();
        service.addTasksToOrder(order.getId(), List.of(newTask("Task")));
        service.diagnoseOrder(order.getId());
        service.approveOrder(order.getId());
        return service.assignMechanic(order.getId(), mechanic.getId());
    }

    private RepairOrder startedOrder() {
        Mechanic mechanic = service.registerMechanic(
                new Mechanic("Mechanic " + UUID.randomUUID(), "Engine"));
        RepairOrder approved = approvedOrder(mechanic);
        return service.startOrder(approved.getId());
    }
}