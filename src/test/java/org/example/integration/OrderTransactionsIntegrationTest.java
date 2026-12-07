package org.example.integration;

import org.example.Constants;
import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.exception.BusinessRuleViolationException;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("integration")
@SpringBootTest
class OrderTransactionsIntegrationTest extends AbstractPostgresTest {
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
    void completeOrder_shouldPersistStatusPriceAndCompletionTime() {
        Fixture fixture = approvedFixture();
        RepairOrder started = service.startOrder(fixture.order().getId());
        RepairOrder persisted = orderRepository.findById(started.getId()).orElseThrow();
        persisted.getTasks().forEach(task ->
                service.completeTask(persisted.getId(), task.getId()));

        RepairOrder completed = service.completeOrder(persisted.getId());

        assertEquals(StatusOrder.COMPLETED, completed.getStatus());
        assertNotNull(completed.getCompletedAt());
        assertEquals(0, Constants.MIN_COST.compareTo(completed.getCommercialPrice()));
    }

    @Test
    void addTasksToOrder_shouldSaveNothingWhenBatchIsRejected() {
        Fixture fixture = createdFixture();
        Task duplicate = new Task("Duplicate", new BigDecimal("10.00"), new BigDecimal("5.00"), 20);

        assertThrows(IllegalArgumentException.class,
                () -> service.addTasksToOrder(fixture.order().getId(), List.of(duplicate, duplicate)));

        RepairOrder persisted = orderRepository.findById(fixture.order().getId()).orElseThrow();
        assertEquals(0, persisted.getTasks().size());
    }

    @Test
    void startOrder_shouldRejectBusyMechanicWithBusinessRuleErrorAndKeepStatus() {
        Fixture first = approvedFixture();
        Fixture second = approvedFixture();
        Mechanic mechanic = mechanicRepository.findAll().get(0);
        service.assignMechanic(first.order().getId(), mechanic.getId());
        service.assignMechanic(second.order().getId(), mechanic.getId());

        service.startOrder(first.order().getId());
        BusinessRuleViolationException exception = assertThrows(BusinessRuleViolationException.class,
                () -> service.startOrder(second.order().getId()));

        assertEquals("A mechanic cannot work on two active orders at the same time.", exception.getMessage());
        assertEquals(StatusOrder.APPROVED,
                orderRepository.findById(second.order().getId()).orElseThrow().getStatus());
    }

    private Fixture createdFixture() {
        String suffix = UUID.randomUUID().toString();
        Client client = clientRepository.save(new Client("Client " + suffix, "phone-" + suffix));
        Car car = carRepository.save(new Car("VIN-" + suffix, "Brand", "Model", 2020, client));
        RepairOrder order = service.createOrder(car.getVinCode(), client.getId());
        return new Fixture(order, client, car);
    }

    private Fixture approvedFixture() {
        Fixture fixture = createdFixture();
        service.addTasksToOrder(fixture.order().getId(), List.of(
                new Task("Task", new BigDecimal("100.00"), new BigDecimal("100.00"), 30)));
        RepairOrder diagnosed = service.diagnoseOrder(fixture.order().getId());
        RepairOrder approved = service.approveOrder(diagnosed.getId());
        Mechanic mechanic = mechanicRepository.save(
                new Mechanic("Mechanic " + UUID.randomUUID(), "Engine"));
        approved = service.assignMechanic(approved.getId(), mechanic.getId());
        return new Fixture(approved, fixture.client(), fixture.car());
    }

    private record Fixture(RepairOrder order, Client client, Car car) {}
}
