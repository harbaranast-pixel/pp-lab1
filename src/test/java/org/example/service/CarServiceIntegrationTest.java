package org.example.service;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class CarServiceIntegrationTest {
    @Autowired
    private AutoRepairService autoRepairService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void completeOrder_shouldPersistStatusPriceAndCompletionTime() {
        // Given
        Client client = createClient();
        Car car = createCar(client);
        Mechanic mechanic = createMechanic();
        RepairOrder order = autoRepairService.createOrder(car.getVinCode(), client.getId());
        autoRepairService.addTasksToOrder(order.getId(),
                List.of(new Task("Repair", new BigDecimal("100.00"), new BigDecimal("50.00"), 30)));
        Long taskId = transactionTemplate.execute(status ->
                autoRepairService.getOrder(order.getId()).getTasks().get(0).getId());

        // When
        autoRepairService.assignMechanic(order.getId(), mechanic.getId());
        autoRepairService.diagnoseOrder(order.getId());
        autoRepairService.approveOrder(order.getId());
        autoRepairService.startOrder(order.getId());
        autoRepairService.completeTask(order.getId(), taskId);
        autoRepairService.completeOrder(order.getId());
        RepairOrder reloadedOrder = transactionTemplate.execute(
                status -> autoRepairService.getOrder(order.getId()));

        // Then
        assertEquals(StatusOrder.COMPLETED, reloadedOrder.getStatus());
        assertNotNull(reloadedOrder.getCommercialPrice());
        assertEquals(0, new BigDecimal("500.00").compareTo(reloadedOrder.getCommercialPrice()));
        assertNotNull(reloadedOrder.getCompletedAt());
    }

    @Test
    void addTasksToOrder_shouldRollbackDuplicateTaskBatch() {
        // Given
        Client client = createClient();
        Car car = createCar(client);
        RepairOrder order = autoRepairService.createOrder(car.getVinCode(), client.getId());
        Task task = new Task("Valid task", new BigDecimal("20.00"), new BigDecimal("10.00"), 15);
        List<Task> duplicateBatch = List.of(task, task);

        // When
        assertThrows(IllegalArgumentException.class,
                () -> autoRepairService.addTasksToOrder(order.getId(), duplicateBatch));
        long tasksPersisted = autoRepairService.getTaskCount(order.getId());

        // Then
        assertEquals(0, tasksPersisted);
    }

    private Client createClient() {
        String unique = UUID.randomUUID().toString();
        return autoRepairService.registerClient(new Client("Integration client " + unique, unique));
    }

    private Car createCar(Client client) {
        return autoRepairService.registerCar(new Car(
                UUID.randomUUID().toString(), "Toyota", "Camry", 2020, client));
    }

    private Mechanic createMechanic() {
        String unique = UUID.randomUUID().toString();
        return autoRepairService.registerMechanic(new Mechanic("Integration mechanic " + unique, "General"));
    }
}
