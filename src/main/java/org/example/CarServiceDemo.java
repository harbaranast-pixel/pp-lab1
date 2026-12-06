package org.example;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.Task;
import org.example.service.AutoRepairService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@SpringBootApplication
public class CarServiceDemo implements CommandLineRunner {
    private AutoRepairService autoRepairService;
    private Environment environment;
    private TransactionTemplate transactionTemplate;

    public CarServiceDemo(
            AutoRepairService autoRepairService,
            Environment environment,
            TransactionTemplate transactionTemplate
    ) {
        this.autoRepairService = autoRepairService;
        this.environment = environment;
        this.transactionTemplate = transactionTemplate;
    }

    public static void main(String[] args) {
        SpringApplication.run(CarServiceDemo.class, args);
    }

    @Override
    public void run(String... args) {
        if (Arrays.asList(environment.getActiveProfiles()).contains("test")) {
            return;
        }

        System.out.println("=== Scenario 1: Load existing orders from PostgreSQL ===");
        transactionTemplate.executeWithoutResult(status -> {
            List<RepairOrder> existingOrders = autoRepairService.getAllOrders();
            System.out.println("Orders loaded from PostgreSQL: " + existingOrders.size());
            existingOrders.forEach(order -> System.out.println(
                    "Order " + order.getId()
                            + " - " + order.getStatus()
                            + ", tasks: " + order.getTasks().size()
            ));
        });

        Client client = autoRepairService.findClientByPhone("555-0100")
                .orElseGet(() -> autoRepairService.registerClient(new Client("Alex Morgan", "555-0100")));
        Car car = autoRepairService.findCarByVin("DEMO-CAR-001")
                .orElseGet(() -> autoRepairService.registerCar(
                        new Car("DEMO-CAR-001", "Toyota", "Corolla", 2022, client)));
        Mechanic mechanic = autoRepairService.findMechanicByNameAndSpecialization("Jordan Lee", "Motor")
                .orElseGet(() -> autoRepairService.registerMechanic(new Mechanic("Jordan Lee", "Motor")));

        System.out.println("\n=== Scenario 2: Full repair order lifecycle ===");
        transactionTemplate.executeWithoutResult(status -> {
            RepairOrder order = autoRepairService.createOrder(car.getVinCode(), client.getId());
            RepairOrder orderWithTasks = autoRepairService.addTasksToOrder(order.getId(), List.of(
                    createTask("Oil change", "35.50", "10.00"),
                    createTask("Brake service", "120.00", "45.75")
            ));
            autoRepairService.assignMechanic(order.getId(), mechanic.getId());
            autoRepairService.diagnoseOrder(order.getId());
            autoRepairService.approveOrder(order.getId());
            autoRepairService.startOrder(order.getId());

            orderWithTasks.getTasks().stream()
                    .map(Task::getId)
                    .forEach(taskId -> autoRepairService.completeTask(order.getId(), taskId));

            RepairOrder completedOrder = autoRepairService.completeOrder(order.getId());
            System.out.println("Completed order " + completedOrder.getId()
                    + ", commercial price: " + completedOrder.getCommercialPrice()
                    + ", completed at: " + completedOrder.getCompletedAt());
        });

        System.out.println("\n=== Scenario 3: Busy mechanic business rule check ===");
        demonstrateBusyMechanicConstraint(car, client);

        System.out.println("\n=== Scenario 4: Duplicate task batch rejection ===");
        demonstrateDuplicateTaskBatch(car, client);
    }

    private void demonstrateBusyMechanicConstraint(Car car, Client client) {
        Mechanic tempMechanic = autoRepairService.registerMechanic(
                new Mechanic("Taylor Brooks " + System.nanoTime(), "Diagnostics"));

        RepairOrder firstOrder = autoRepairService.createOrder(car.getVinCode(), client.getId());
        autoRepairService.addTasksToOrder(firstOrder.getId(), List.of(
                createTask("Engine diagnostics", "0.00", "30.00")
        ));
        autoRepairService.assignMechanic(firstOrder.getId(), tempMechanic.getId());
        autoRepairService.diagnoseOrder(firstOrder.getId());
        autoRepairService.approveOrder(firstOrder.getId());
        autoRepairService.startOrder(firstOrder.getId());

        RepairOrder secondOrder = autoRepairService.createOrder(car.getVinCode(), client.getId());
        try {
            autoRepairService.assignMechanic(secondOrder.getId(), tempMechanic.getId());
        } catch (IllegalStateException exception) {
            System.out.println("Business rule enforced: " + exception.getMessage());
        }
    }

    private void demonstrateDuplicateTaskBatch(Car car, Client client) {
        RepairOrder order = autoRepairService.createOrder(car.getVinCode(), client.getId());
        Task task = createTask("Valid task", "20.00", "10.00");

        try {
            autoRepairService.addTasksToOrder(order.getId(), List.of(task, task));
        } catch (IllegalArgumentException exception) {
            long persistedTasks = autoRepairService.getTaskCount(order.getId());
            System.out.println("Batch rejected: " + exception.getMessage());
            System.out.println("Tasks persisted after rollback: " + persistedTasks);
        }
    }

    private Task createTask(String description, String detailPrice, String workPrice) {
        return new Task(description, new BigDecimal(detailPrice), new BigDecimal(workPrice), 0);
    }
}