package org.example.service;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.repository.RepairOrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CarServiceIntegrationTest {
    @Autowired
    private CarService carService;

    @Autowired
    private RepairOrderRepository orderRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void completeOrder_PersistsStatusCommercialPriceAndCompletionTime() {
        // Given
        Client client = createClient();
        Car car = createCar(client);
        Mechanic mechanic = createMechanic();
        RepairOrder order = carService.createOrder(car, client);
        carService.addTasksToOrder(order.getId(),
                List.of(task("Repair", "100.00", "50.00")));

        Long taskId = transactionTemplate.execute(status ->
                orderRepository.findById(order.getId())
                        .orElseThrow()
                        .getTasks()
                        .getFirst()
                        .getId()
        );

        carService.assignMechanic(order.getId(), mechanic);
        carService.diagnoseOrder(order.getId());
        carService.approveOrder(order.getId());
        carService.startOrder(order.getId());
        carService.completeTask(order.getId(), taskId);

        // When
        carService.completeOrder(order.getId());
        RepairOrder reloadedOrder = orderRepository.findById(order.getId()).orElseThrow();

        // Then
        assertEquals(StatusOrder.COMPLETED, reloadedOrder.getStatus());
        assertNotNull(reloadedOrder.getCommercialPrice());
        assertEquals(0, new BigDecimal("500.00").compareTo(reloadedOrder.getCommercialPrice()));
        assertNotNull(reloadedOrder.getCompletedAt());
    }

    @Test
    void addTasksToOrder_WithInvalidBatchRollsBackAllTasks() {
        // Given
        Client client = createClient();
        Car car = createCar(client);
        RepairOrder order = carService.createOrder(car, client);
        List<Task> batch = List.of(
                task("Valid task", "20.00", "10.00"),
                task("Invalid task", "-1.00", "10.00")
        );

        // When
        assertThrows(IllegalArgumentException.class,
                () -> carService.addTasksToOrder(order.getId(), batch));
        long tasksPersisted = carService.getTaskCount(order.getId());

        // Then
        assertEquals(0, tasksPersisted);
    }

    private Client createClient() {
        String unique = UUID.randomUUID().toString();
        Client client = new Client();
        client.setName("Integration client " + unique);
        client.setPhone(unique);
        return carService.registerClient(client);
    }

    private Car createCar(Client client) {
        Car car = new Car();
        car.setVinCode(UUID.randomUUID().toString());
        car.setBrand("Toyota");
        car.setModel("Camry");
        car.setYear(2020);
        car.setOwner(client);
        return carService.registerCar(car);
    }

    private Mechanic createMechanic() {
        String unique = UUID.randomUUID().toString();
        Mechanic mechanic = new Mechanic();
        mechanic.setName("Integration mechanic " + unique);
        mechanic.setSpecialization("General");
        return carService.registerMechanic(mechanic);
    }

    private Task task(String description, String detailPrice, String workPrice) {
        Task task = new Task();
        task.setDescription(description);
        task.setDetailPrice(new BigDecimal(detailPrice));
        task.setWorkPrice(new BigDecimal(workPrice));
        return task;
    }
}
